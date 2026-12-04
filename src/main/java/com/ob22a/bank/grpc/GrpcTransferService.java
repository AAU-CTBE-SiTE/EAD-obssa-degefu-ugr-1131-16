package com.ob22a.bank.grpc;

import com.ob22a.bank.grpc.gen.AccountEvent;
import com.ob22a.bank.grpc.gen.CreateTransferRequest;
import com.ob22a.bank.grpc.gen.TransferResponse;
import com.ob22a.bank.grpc.gen.TransferServiceGrpc;
import com.ob22a.bank.grpc.gen.WatchAccountRequest;
import com.ob22a.bank.model.Account;
import com.ob22a.bank.security.RequestContext;
import com.ob22a.bank.service.AccountService;
import com.ob22a.bank.service.MoneyUtil;
import com.ob22a.bank.service.TransferService;
import com.ob22a.bank.web.error.ApiException;
import io.grpc.Status;
import io.grpc.stub.StreamObserver;
import org.springframework.context.annotation.Profile;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.util.concurrent.TimeUnit;

@Profile("grpc")
@Service
public class GrpcTransferService extends TransferServiceGrpc.TransferServiceImplBase {

    private final TransferService transferService;
    private final AccountService accountService;

    public GrpcTransferService(TransferService transferService, AccountService accountService) {
        this.transferService = transferService;
        this.accountService = accountService;
    }

    @Override
    public void createTransfer(CreateTransferRequest request, StreamObserver<TransferResponse> responseObserver) {
        try {
            RequestContext.setUserId(request.getUserId());
            BigDecimal amount = BigDecimal.valueOf(request.getAmountMinor(), 2);
            var restRequest = new com.ob22a.bank.web.dto.CreateTransferRequest(
                    request.getFromAccount(),
                    request.getToAccount(),
                    MoneyUtil.toPlainString(amount),
                    request.getCurrency()
            );
            var created = transferService.createTransfer(restRequest, request.getIdempotencyKey());

            TransferResponse response = TransferResponse.newBuilder()
                    .setTransferId(created.id())
                    .setStatus(created.status())
                    .setAmount(created.amount())
                    .setCurrency(created.currency())
                    .build();
            responseObserver.onNext(response);
            responseObserver.onCompleted();
        } catch (ApiException ex) {
            responseObserver.onError(mapApiException(ex).asRuntimeException());
        } catch (Exception ex) {
            responseObserver.onError(Status.INTERNAL.withDescription(ex.getMessage()).asRuntimeException());
        } finally {
            RequestContext.clear();
        }
    }

    @Override
    public void watchAccount(WatchAccountRequest request, StreamObserver<AccountEvent> responseObserver) {
        try {
            RequestContext.setUserId(request.getUserId());
            Account account = accountService.requireOwnedAccount(request.getId());

            for (int i = 1; i <= 5; i++) {
                AccountEvent event = AccountEvent.newBuilder()
                        .setAccountId(account.getId())
                        .setBalance(MoneyUtil.toPlainString(account.getBalance()))
                        .setCurrency(account.getCurrency())
                        .setSequence(i)
                        .build();
                responseObserver.onNext(event);
                TimeUnit.MILLISECONDS.sleep(120);
            }
            responseObserver.onCompleted();
        } catch (ApiException ex) {
            responseObserver.onError(mapApiException(ex).asRuntimeException());
        } catch (InterruptedException ex) {
            Thread.currentThread().interrupt();
            responseObserver.onError(Status.CANCELLED.withDescription("stream interrupted").asRuntimeException());
        } catch (Exception ex) {
            responseObserver.onError(Status.INTERNAL.withDescription(ex.getMessage()).asRuntimeException());
        } finally {
            RequestContext.clear();
        }
    }

    private Status mapApiException(ApiException ex) {
        return switch (ex.getStatus().value()) {
            case 400 -> Status.INVALID_ARGUMENT.withDescription(ex.getMessage());
            case 404 -> Status.NOT_FOUND.withDescription(ex.getMessage());
            case 409 -> Status.ABORTED.withDescription(ex.getMessage());
            case 422 -> Status.FAILED_PRECONDITION.withDescription(ex.getMessage());
            case 403 -> Status.PERMISSION_DENIED.withDescription(ex.getMessage());
            default -> Status.INTERNAL.withDescription(ex.getMessage());
        };
    }
}
