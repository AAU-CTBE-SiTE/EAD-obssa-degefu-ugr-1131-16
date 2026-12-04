package com.ob22a.bank.web;

import com.ob22a.bank.service.AccountService;
import com.ob22a.bank.web.dto.AccountPageResponse;
import com.ob22a.bank.web.dto.AccountResponse;
import com.ob22a.bank.web.dto.CreateAccountRequest;
import com.ob22a.bank.web.dto.PatchAccountRequest;
import com.ob22a.bank.web.dto.TransactionResponse;
import com.ob22a.bank.web.error.ApiException;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.support.ServletUriComponentsBuilder;

import java.net.URI;
import java.util.List;

@RestController
@RequestMapping("/v1/accounts")
public class AccountController {

    private final AccountService accountService;

    public AccountController(AccountService accountService) {
        this.accountService = accountService;
    }

    @GetMapping
    public AccountPageResponse listAccounts(
            @RequestParam(required = false) String owner,
            @RequestParam(required = false) Integer limit,
            @RequestParam(required = false) String after) {
        return accountService.listAccounts(owner, limit, after);
    }

    @GetMapping("/{id}")
    public ResponseEntity<AccountResponse> getAccount(@PathVariable String id) {
        AccountResponse account = accountService.getAccount(id);
        return ResponseEntity.ok()
                .eTag(etag(account.version()))
                .body(account);
    }

    @PostMapping
    public ResponseEntity<AccountResponse> createAccount(@Valid @RequestBody CreateAccountRequest request) {
        AccountResponse created = accountService.createAccount(request);
        URI location = ServletUriComponentsBuilder.fromCurrentRequest()
                .path("/{id}")
                .buildAndExpand(created.id())
                .toUri();
        return ResponseEntity.created(location)
                .eTag(etag(created.version()))
                .body(created);
    }

    @GetMapping("/{id}/transactions")
    public List<TransactionResponse> listTransactions(@PathVariable String id) {
        return accountService.listTransactions(id);
    }

    @PatchMapping("/{id}")
    public ResponseEntity<AccountResponse> patchAccount(
            @PathVariable String id,
            @RequestHeader(value = "If-Match", required = false) String ifMatch,
            @Valid @RequestBody PatchAccountRequest request) {

        if (ifMatch == null || ifMatch.isBlank()) {
            throw new ApiException(
                    HttpStatus.PRECONDITION_REQUIRED,
                    "Missing If-Match",
                    "PATCH /v1/accounts/{id} requires If-Match"
            );
        }

        long expectedVersion = parseEtag(ifMatch);
        AccountResponse updated = accountService.patchAccount(id, request, expectedVersion);
        return ResponseEntity.ok()
                .eTag(etag(updated.version()))
                .body(updated);
    }

    private String etag(long version) {
        return "\"" + version + "\"";
    }

    private long parseEtag(String ifMatch) {
        String cleaned = ifMatch.trim();
        if (cleaned.startsWith("W/")) {
            cleaned = cleaned.substring(2).trim();
        }
        if (cleaned.startsWith("\"") && cleaned.endsWith("\"") && cleaned.length() >= 2) {
            cleaned = cleaned.substring(1, cleaned.length() - 1);
        }
        try {
            return Long.parseLong(cleaned);
        } catch (NumberFormatException ex) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "Invalid If-Match", "If-Match must be a quoted version ETag");
        }
    }
}
