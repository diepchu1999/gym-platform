package com.gym.contract.adapter.in.rest.admin;

import com.gym.contract.adapter.in.rest.admin.response.ContractDetailResponse;
import com.gym.contract.application.command.SignContractCommand;
import com.gym.contract.application.port.in.GetContractUseCase;
import com.gym.contract.application.port.in.SignContractUseCase;
import com.gym.contract.application.query.GetContractQuery;
import com.gym.shared.api.ApiResponse;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/admin/contracts")
class AdminContractController {
    private final GetContractUseCase getContract;
    private final SignContractUseCase signContract;

    AdminContractController(
            GetContractUseCase getContract,
            SignContractUseCase signContract
    ) {
        this.getContract = getContract;
        this.signContract = signContract;
    }

    @GetMapping("/{contractCode}")
    ApiResponse<ContractDetailResponse> get(
            @AuthenticationPrincipal Jwt jwt,
            @PathVariable String contractCode
    ) {
        ContractDetailResponse response = ContractDetailResponse.fromDomain(
                getContract.handle(GetContractQuery.from(contractCode, jwt.getSubject()))
        );
        return ApiResponse.success("CONTRACT_FETCHED", "Contract fetched", response);
    }

    @PostMapping("/{contractCode}/sign")
    ApiResponse<ContractDetailResponse> sign(
            @AuthenticationPrincipal Jwt jwt,
            @PathVariable String contractCode
    ) {
        ContractDetailResponse response = ContractDetailResponse.fromDomain(
                signContract.handle(SignContractCommand.from(contractCode, jwt.getSubject()))
        );
        return ApiResponse.success("CONTRACT_SIGNED", "Contract signed", response);
    }
}
