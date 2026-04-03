package com.example.reservationsystem.web;

import java.time.LocalDateTime;

public record ErrorResponseDto(
        String massage,
        String detailedMessage,
        LocalDateTime errorTime
) {
}
