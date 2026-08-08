package com.gym.massage.application.service;

import com.gym.massage.application.port.in.QueryMassageServiceUseCase;
import com.gym.massage.application.port.out.ReadMassagePort;
import com.gym.massage.application.query.GetMassageServiceQuery;
import com.gym.massage.application.query.SearchMassageServicesQuery;
import com.gym.massage.application.view.MassageServiceDetail;
import com.gym.security.api.BranchAuthorizationService;
import com.gym.security.api.SecurityPermission;
import com.gym.shared.api.PageResponse;
import com.gym.shared.error.DomainException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
class MassageServiceQueryService implements QueryMassageServiceUseCase {
    private final ReadMassagePort readPort;
    private final BranchAuthorizationService authorizationService;

    MassageServiceQueryService(
            ReadMassagePort readPort,
            BranchAuthorizationService authorizationService
    ) {
        this.readPort = readPort;
        this.authorizationService = authorizationService;
    }

    @Override
    @Transactional(readOnly = true)
    public MassageServiceDetail get(GetMassageServiceQuery query) {
        requireView(query.keycloakUserId(), query.branchCode());
        return MassageAssemblers.service(readPort.findServiceByCode(query.serviceCode())
                .orElseThrow(() -> DomainException.notFound(
                        "Massage service not found: " + query.serviceCode()
                )));
    }

    @Override
    @Transactional(readOnly = true)
    public PageResponse<MassageServiceDetail> search(SearchMassageServicesQuery query) {
        requireView(query.keycloakUserId(), query.branchCode());
        return readPort.searchServices(new ReadMassagePort.ServiceSearchCriteria(
                query.keyword(),
                query.active(),
                query.pageIndex(),
                query.size()
        )).map(MassageAssemblers::service);
    }

    private void requireView(String keycloakUserId, String branchCode) {
        authorizationService.requireBranchPermission(
                keycloakUserId,
                branchCode,
                SecurityPermission.MASSAGE_VIEW
        );
    }
}
