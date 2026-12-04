package com.ob22a.bank.grpc;

import com.ob22a.bank.grpc.gen.CreateTransferRequest;
import com.ob22a.bank.grpc.gen.TransferResponse;
import com.ob22a.bank.grpc.gen.TransferServiceGrpc;
import com.ob22a.bank.grpc.gen.WatchAccountRequest;
import io.grpc.Deadline;
import io.grpc.ManagedChannel;
import io.grpc.ManagedChannelBuilder;
import io.grpc.StatusRuntimeException;

import java.util.Iterator;
import java.util.concurrent.TimeUnit;

/**
 * Standalone educational client for Lab 6.
 * Run the Spring Boot app first, then:
 *   mvn -q exec:java -Dexec.mainClass=com.ob22a.bank.grpc.GrpcTransferClientDemo
 */
public class GrpcTransferClientDemo {

    public static void main(String[] args) throws Exception {
        ManagedChannel channel = ManagedChannelBuilder.forAddress("localhost", 9090)
                .usePlaintext()
                .build();

        TransferServiceGrpc.TransferServiceBlockingStub stub =
                TransferServiceGrpc.newBlockingStub(channel);

        try {
            System.out.println("=== Unary CreateTransfer ===");
            TransferResponse created = stub.createTransfer(CreateTransferRequest.newBuilder()
                    .setFromAccount("ACC-001")
                    .setToAccount("ACC-003")
                    .setAmountMinor(2500) // 25.00 ETB
                    .setCurrency("ETB")
                    .setIdempotencyKey("grpc-demo-key-1")
                    .setUserId("USER-A")
                    .build());
            System.out.println(created);

            System.out.println("=== Server stream WatchAccount with 300ms deadline ===");
            try {
                Iterator<com.ob22a.bank.grpc.gen.AccountEvent> events = stub
                        .withDeadline(Deadline.after(300, TimeUnit.MILLISECONDS))
                        .watchAccount(WatchAccountRequest.newBuilder()
                                .setId("ACC-001")
                                .setUserId("USER-A")
                                .build());
                while (events.hasNext()) {
                    System.out.println(events.next());
                }
            } catch (StatusRuntimeException ex) {
                System.out.println("Observed gRPC status: " + ex.getStatus());
                // Expect DEADLINE_EXCEEDED when the stream sleeps longer than 300ms.
            }
        } finally {
            channel.shutdownNow();
        }
    }
}
