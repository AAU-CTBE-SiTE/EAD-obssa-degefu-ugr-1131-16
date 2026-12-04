package com.ob22a.bank.grpc;

import io.grpc.Server;
import io.grpc.netty.shaded.io.grpc.netty.NettyServerBuilder;
import io.grpc.protobuf.services.ProtoReflectionService;
import jakarta.annotation.PreDestroy;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Profile;
import org.springframework.stereotype.Component;

import jakarta.annotation.PostConstruct;
import java.io.IOException;

/**
 * Starts a plaintext gRPC server when profile {@code grpc} is active.
 */
@Profile("grpc")
@Component
public class ManualGrpcServer {

    private static final Logger log = LoggerFactory.getLogger(ManualGrpcServer.class);

    private final GrpcTransferService transferService;
    private final int port;
    private Server server;

    public ManualGrpcServer(
            GrpcTransferService transferService,
            @Value("${grpc.server.port:9090}") int port) {
        this.transferService = transferService;
        this.port = port;
    }

    @PostConstruct
    public void start() throws IOException {
        server = NettyServerBuilder.forPort(port)
                .addService(transferService)
                .addService(ProtoReflectionService.newInstance())
                .build()
                .start();
        log.info("gRPC server started on port {}", port);
    }

    @PreDestroy
    public void stop() {
        if (server != null) {
            server.shutdown();
        }
    }
}
