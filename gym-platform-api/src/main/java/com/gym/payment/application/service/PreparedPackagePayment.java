package com.gym.payment.application.service;

import com.gym.contract.api.ContractRef;
import com.gym.membership.api.PackagePlanRef;

record PreparedPackagePayment(PackagePlanRef packagePlan, ContractRef contract) {
}
