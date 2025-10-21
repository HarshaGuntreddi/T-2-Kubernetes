package com.kaiburr.tasks.core;

import io.fabric8.kubernetes.api.model.Pod;
import io.fabric8.kubernetes.api.model.PodBuilder;
import io.fabric8.kubernetes.api.model.PodStatus;
import io.fabric8.kubernetes.client.KubernetesClient;
import io.fabric8.kubernetes.client.KubernetesClientBuilder;
import org.springframework.stereotype.Component;

import java.time.Instant;
import java.util.Locale;
import java.util.UUID;
import java.util.concurrent.TimeUnit;

@Component
public class K8sPodRunner {

    private final KubernetesClient client;
    private final String namespace;

    public K8sPodRunner() {
        this.client = new KubernetesClientBuilder().build();
        String ns = System.getenv("EXEC_NAMESPACE");
        if (ns == null || ns.isBlank()) ns = "default";
        this.namespace = ns;
    }

    public Result run(String command) throws InterruptedException {
        Instant start = Instant.now();
        String name = "task-exec-" + UUID.randomUUID().toString().substring(0, 8).toLowerCase(Locale.ROOT);

        Pod pod = new PodBuilder()
                .withNewMetadata()
                    .withName(name)
                    .withNamespace(namespace)
                    .addToLabels("app", "tasks-exec")
                .endMetadata()
                .withNewSpec()
                    .withRestartPolicy("Never")
                    .withActiveDeadlineSeconds(120L)
                    .addNewContainer()
                        .withName("runner")
                        .withImage("busybox:1.36.1")
                        .withCommand("sh", "-c", command)
                    .endContainer()
                .endSpec()
                .build();

        client.pods().inNamespace(namespace).resource(pod).create();
        client.pods().inNamespace(namespace).withName(name).waitUntilCondition(
                p -> p != null && p.getStatus() != null &&
                        ("Succeeded".equals(p.getStatus().getPhase()) || "Failed".equals(p.getStatus().getPhase())),
                120, TimeUnit.SECONDS);

        String logs = client.pods().inNamespace(namespace).withName(name).getLog();
        PodStatus status = client.pods().inNamespace(namespace).withName(name).get().getStatus();
        Instant end = Instant.now();
        client.pods().inNamespace(namespace).withName(name).delete();
        return new Result(logs, start, end, status != null ? status.getPhase() : "Unknown");
    }

    public static class Result {
        public final String output;
        public final Instant startTime;
        public final Instant endTime;
        public final String phase;

        public Result(String output, Instant startTime, Instant endTime, String phase) {
            this.output = output;
            this.startTime = startTime;
            this.endTime = endTime;
            this.phase = phase;
        }
    }
}
