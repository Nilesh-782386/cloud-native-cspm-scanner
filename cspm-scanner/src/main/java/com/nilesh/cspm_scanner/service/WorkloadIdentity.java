package com.nilesh.cspm_scanner.service;

import io.fabric8.kubernetes.api.model.ObjectMeta;
import io.fabric8.kubernetes.api.model.Pod;

public final class WorkloadIdentity {

    private WorkloadIdentity() {
    }

    public static String from(Pod pod) {
        if (pod == null) {
            return null;
        }

        ObjectMeta metadata = pod.getMetadata();
        if (metadata == null) {
            return null;
        }

        if (metadata.getLabels() != null) {
            if (metadata.getLabels().containsKey("app.kubernetes.io/name")) {
                return metadata.getLabels().get("app.kubernetes.io/name");
            }
            if (metadata.getLabels().containsKey("app")) {
                return metadata.getLabels().get("app");
            }
        }

        return metadata.getName();
    }
}
