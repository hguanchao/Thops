package com.th.devops.biz.constant;

/**
 * 业务错误码
 */
public interface DevopsError {

    int REPO_CONNECT = 40001;
    int CODE_CONFLICT = 40002;
    int REPO_NOT_BOUND = 40003;
    int APP_ARCHIVED = 40004;
    int ARTIFACT_NOT_PROMOTED = 40005;
    int GATE_NOT_PASSED = 40006;

    int JENKINS = 50001;
    int HARBOR = 50002;
    int IM = 50003;
    int AI = 50004;
}
