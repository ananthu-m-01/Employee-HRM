package com.employeehrm.service;

import com.employeehrm.exception.InvalidRequestException;
import com.employeehrm.repository.AccountRepository;
import com.employeehrm.security.Roles;
import com.employeehrm.security.SignedIn;
import org.springframework.stereotype.Component;

/** HR for one country can't act on other people in HR. Otherwise they could take over wider access, or approve each other. */
@Component
class HrGuard {
    private final AccountRepository accounts;

    HrGuard(AccountRepository accounts) {
        this.accounts = accounts;
    }

    void check(Long employeeId, SignedIn signedIn, String field, String what) {
        if (signedIn.isLimited() && accounts.findByEmployeeId(employeeId).filter(account -> Roles.HR.equals(account.getRole())).isPresent()) {
            throw new InvalidRequestException(field, "This person has HR access, so only HR for all countries can change their " + what + ".");
        }
    }
}
