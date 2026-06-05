package com.leavemanagementsystem.authservice.Security;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpSession;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.util.Optional;

@Service
@RequiredArgsConstructor
public class EstablishSessionService {

    private final LoginTicketService loginTicketService;

    public Optional<AuthSessionCookieCodec.SessionTokens> resolvePendingTokens(
            String ticket,
            HttpServletRequest request
    ) {
        Optional<AuthSessionCookieCodec.SessionTokens> fromTicket = loginTicketService.consumeTicket(ticket);
        if (fromTicket.isPresent()) {
            return fromTicket;
        }

        HttpSession session = request.getSession(false);
        if (session == null) {
            return Optional.empty();
        }

        Object access = session.getAttribute(AuthSessionAttributes.PENDING_ACCESS_TOKEN);
        Object refresh = session.getAttribute(AuthSessionAttributes.PENDING_REFRESH_TOKEN);
        session.removeAttribute(AuthSessionAttributes.PENDING_ACCESS_TOKEN);
        session.removeAttribute(AuthSessionAttributes.PENDING_REFRESH_TOKEN);

        if (access instanceof String accessToken
                && refresh instanceof String refreshToken
                && !accessToken.isBlank()
                && !refreshToken.isBlank()) {
            return Optional.of(new AuthSessionCookieCodec.SessionTokens(accessToken, refreshToken));
        }

        return Optional.empty();
    }
}
