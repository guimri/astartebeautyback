package com.astarte.beauty.dto.auth;

import com.astarte.beauty.dto.customer.CustomerResponse;

public record LoginResponse(String token, CustomerResponse customer) {
}
