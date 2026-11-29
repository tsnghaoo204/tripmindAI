package com.tripmind.services;

import com.tripmind.domains.requests.ExpenseRequest;
import com.tripmind.domains.responses.ExpenseResponse;
import com.tripmind.enums.ExpenseCategory;

import java.time.LocalDate;
import java.util.List;

public interface ExpenseService {

    ExpenseResponse create(String userId, String tripId, ExpenseRequest request);

    List<ExpenseResponse> list(String userId, String tripId, ExpenseCategory category, LocalDate from, LocalDate to);

    ExpenseResponse update(String userId, String expenseId, ExpenseRequest request);

    void delete(String userId, String expenseId);
}
