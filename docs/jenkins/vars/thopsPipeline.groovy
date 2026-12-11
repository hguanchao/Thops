// Thops Jenkins 共享库示例（放到 Jenkins Shared Library 仓库 vars/thopsPipeline.groovy）
// 依赖插件：Workflow、Pipeline Utility Steps、HTTP Request、Credentials Binding
// 凭据：thops-callback-secret（与平台 thops.devops.callback-secret 一致）
// 回调：阶段 /api/callback/stage、门禁 /api/callback/gate、制品 /api/callback/artifact

def call(Map args) {
    def runId = args.runId
    def stageKey = args.stageKey
    def tasks = args.tasksJson ? readJSON(text: args.tasksJson) : []
    def callbackUrl = args.callbackUrl
    def startedAt = new Date().format("yyyy-MM-dd'T'HH:mm:ssXXX")
    def status = 2
    def exitCode = 0
    def logBuffer = new StringBuilder()

    try {
        tasks.each { task ->
            logBuffer.append("===== ${task.key} / ${task.plugin} =====\n")
            int code = executeTask(task, logBuffer, args)
            if (code != 0) {
                exitCode = code
                if (!(task.continueOnFail as boolean)) {
                    status = 3
                    throw new RuntimeException("task ${task.key} failed with exit code ${code}")
                }
                logBuffer.append("task ${task.key} failed but continueOnFail=true\n")
            }
        }
    } catch (Exception e) {
        status = 3
        logBuffer.append("ERROR: ${e.message}\n")
    } finally {
        def finishedAt = new Date().format("yyyy-MM-dd'T'HH:mm:ssXXX")
        callback(callbackUrl, [
            runId    : runId,
            stageKey : stageKey,
            buildNo  : env.BUILD_NUMBER as Integer,
            status   : status,
            exitCode : exitCode,
            startedAt: startedAt,
            finishedAt: finishedAt,
            logTail  : tail(logBuffer.toString(), 200 * 1024)
        ])
    }
    if (status != 2) {
        error("Thops stage ${stageKey} failed")
    }
}

@NonCPS
def tail(String text, int maxBytes) {
    byte[] bytes = text.getBytes('UTF-8')
    if (bytes.length <= maxBytes) {
        return text
    }
    int start = bytes.length - maxBytes
    return "...[truncated]\n" + new String(bytes, start, bytes.length - start, 'UTF-8')
}

def runShell(String script, StringBuilder logBuffer) {
    def output = sh(returnStdout: true, script: "${script} 2>&1; echo __THOPS_EXIT__\$?").trim()
    logBuffer.append(output).append('\n')
    def marker = output.lastIndexOf('__THOPS_EXIT__')
    return marker >= 0 ? (output.substring(marker + '__THOPS_EXIT__'.length()).trim() as int) : 1
}

def executeTask(task, logBuffer, args) {
    def params = task.with ?: [:]
    switch (task.plugin) {
        case 'git-checkout':
            git url: env.GIT_URL ?: '', branch: env.BRANCH ?: 'main'
            return 0
        case 'maven-build':
            return runShell("mvn -B ${params.goal ?: 'clean package -DskipTests'}", logBuffer)
        case 'node-build':
            return runShell("${params.command ?: 'npm ci && npm run build'}", logBuffer)
        case 'docker-build':
            def image = params.image ?: "${env.APP_CODE}:${env.BUILD_NUMBER}"
            return runShell("docker build -f ${params.dockerfile ?: 'Dockerfile'} -t ${image} ${params.context ?: '.'}", logBuffer)
        case 'image-push':
            def image = params.image ?: "${env.APP_CODE}:${env.BUILD_NUMBER}"
            def code = runShell("docker push ${image}", logBuffer)
            if (code == 0) {
                def inspect = sh(returnStdout: true, script: "docker inspect --format '{{index .RepoDigests 0}}' ${image}").trim()
                def digest = inspect.contains('@') ? inspect.split('@')[1] : inspect
                callback(derive(args.callbackUrl, 'artifact'), [
                    runId: args.runId, image: image, tag: env.BUILD_NUMBER as String,
                    digest: digest, branch: env.BRANCH, commitSha: env.COMMIT_SHA
                ])
            }
            return code
        case 'sonar-scan':
            return runShell("mvn -B sonar:sonar -Dsonar.projectKey=${params.projectKey ?: env.APP_CODE}", logBuffer)
        case 'semgrep-scan':
            return runShell("semgrep ci --error --sarif --output semgrep.sarif", logBuffer)
        case 'trivy-scan':
            def severity = params.severity ?: 'HIGH,CRITICAL'
            def target = params.target == 'fs' ? 'fs' : 'image'
            def image = params.image ?: "${env.APP_CODE}:${env.BUILD_NUMBER}"
            def code = runShell("trivy ${target} --exit-code 1 --severity ${severity} --no-progress ${image}", logBuffer)
            gate(args.callbackUrl, args.runId, args.stageKey, task.key, 'high_vuln', code == 0 ? 0 : 1, 1, '<=', code == 0, 'trivy')
            return code
        case 'coverage-check':
            def xml = readFile(file: params.reportPath ?: 'target/site/jacoco/jacoco.xml')
            def matcher = xml =~ /<counter type="LINE" missed="(\d+)" covered="(\d+)"\/>/
            double line = 0
            if (matcher.find()) {
                double missed = matcher.group(1) as double
                double covered = matcher.group(2) as double
                line = (covered + missed) == 0 ? 0 : covered * 100 / (covered + missed)
            }
            double minLine = (params.minLine ?: 80) as double
            boolean passed = line >= minLine
            gate(args.callbackUrl, args.runId, args.stageKey, task.key, 'coverage', line, minLine, '>=', passed, 'jacoco')
            return passed ? 0 : 1
        case 'shell':
            return runShell(params.script ?: 'echo noop', logBuffer)
        default:
            logBuffer.append("platform-only plugin ${task.plugin}, skip in Jenkins\n")
            return 0
    }
}

def gate(String stageCallbackUrl, runId, stageKey, taskKey, metric, actual, threshold, operator, passed, source) {
    callback(derive(stageCallbackUrl, 'gate'), [
        runId: runId, stageKey: stageKey, taskKey: taskKey,
        metric: metric, actual: actual, threshold: threshold, operator: operator,
        passed: passed, source: 'JENKINS', reportUrl: ''
    ])
}

def derive(String stageCallbackUrl, String kind) {
    return stageCallbackUrl.replace('/stage', "/${kind}")
}

def callback(String url, Map body) {
    def json = groovy.json.JsonOutput.toJson(body)
    withCredentials([string(credentialsId: 'thops-callback-secret', variable: 'THOPS_CALLBACK_SECRET')]) {
        def ts = (System.currentTimeMillis() / 1000) as long
        def signature = hmac(ts + '.' + json, env.THOPS_CALLBACK_SECRET)
        httpRequest(
            url: url,
            httpMode: 'POST',
            contentType: 'APPLICATION_JSON',
            customHeaders: [
                [name: 'X-Thops-Timestamp', value: ts as String],
                [name: 'X-Thops-Signature', value: signature]
            ],
            requestBody: json,
            validResponseCodes: '200:299'
        )
    }
}

@NonCPS
def hmac(String content, String secret) {
    def mac = javax.crypto.Mac.getInstance('HmacSHA256')
    mac.init(new javax.crypto.spec.SecretKeySpec(secret.getBytes('UTF-8'), 'HmacSHA256'))
    return mac.doFinal(content.getBytes('UTF-8')).encodeHex().toString()
}
