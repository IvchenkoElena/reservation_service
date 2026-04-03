package com.example.reservationsystem;

import java.time.LocalDateTime;

public record ErrorResponseDto(
        String massage,
        String detailedMessage,
        LocalDateTime errorTime
) {
}
