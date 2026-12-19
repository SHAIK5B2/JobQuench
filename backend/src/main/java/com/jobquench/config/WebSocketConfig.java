package com.jobquench.config;

import com.jobquench.security.CustomUserDetailsService;
import com.jobquench.security.JwtService;
import com.jobquench.security.TokenBlacklistService;
import com.jobquench.security.UserPrincipal;
import io.jsonwebtoken.Claims;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Configuration;
import org.springframework.messaging.Message;
import org.springframework.messaging.MessageChannel;
import org.springframework.messaging.MessagingException;
import org.springframework.messaging.simp.config.ChannelRegistration;
import org.springframework.messaging.simp.config.MessageBrokerRegistry;
import org.springframework.messaging.simp.stomp.StompCommand;
import org.springframework.messaging.simp.stomp.StompHeaderAccessor;
import org.springframework.messaging.support.ChannelInterceptor;
import org.springframework.messaging.support.MessageHeaderAccessor;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.web.socket.config.annotation.EnableWebSocketMessageBroker;
import org.springframework.web.socket.config.annotation.StompEndpointRegistry;
import org.springframework.web.socket.config.annotation.WebSocketMessageBrokerConfigurer;

import java.util.Arrays;

/**
 * STOMP over WebSocket. The CONNECT frame must carry "Authorization: Bearer &lt;jwt&gt;".
 * Each user is addressed by e-mail (Principal name): /user/queue/notifications and /user/queue/messages.
 */
@Configuration
@EnableWebSocketMessageBroker
public class WebSocketConfig implements WebSocketMessageBrokerConfigurer {

    private final JwtService jwtService;
    private final CustomUserDetailsService userDetailsService;
    private final TokenBlacklistService blacklist;
    private final String[] allowedOrigins;

    public WebSocketConfig(JwtService jwtService, CustomUserDetailsService userDetailsService,
                           TokenBlacklistService blacklist, @Value("${app.cors.allowed-origins}") String origins) {
        this.jwtService = jwtService;
        this.userDetailsService = userDetailsService;
        this.blacklist = blacklist;
        this.allowedOrigins = Arrays.stream(origins.split(",")).map(String::trim).toArray(String[]::new);
    }

    @Override
    public void registerStompEndpoints(StompEndpointRegistry registry) {
        registry.addEndpoint("/ws").setAllowedOrigins(allowedOrigins);
    }

    @Override
    public void configureMessageBroker(MessageBrokerRegistry registry) {
        registry.enableSimpleBroker("/queue", "/topic");
        registry.setApplicationDestinationPrefixes("/app");
        registry.setUserDestinationPrefix("/user");
    }

    @Override
    public void configureClientInboundChannel(ChannelRegistration registration) {
        registration.interceptors(new ChannelInterceptor() {
            @Override
            public Message<?> preSend(Message<?> message, MessageChannel channel) {
                StompHeaderAccessor accessor = MessageHeaderAccessor.getAccessor(message, StompHeaderAccessor.class);
                if (accessor != null && StompCommand.CONNECT.equals(accessor.getCommand())) {
                    String header = accessor.getFirstNativeHeader("Authorization");
                    if (header == null || !header.startsWith("Bearer ")) {
                        throw new MessagingException("Missing Authorization header");
                    }
                    try {
                        Claims claims = jwtService.parse(header.substring(7));
                        if (blacklist.isRevoked(claims.getId())) throw new MessagingException("Token revoked");
                        UserPrincipal principal = (UserPrincipal) userDetailsService.loadUserByUsername(claims.getSubject());
                        if (!principal.isEnabled()) throw new MessagingException("Account disabled");
                        accessor.setUser(new UsernamePasswordAuthenticationToken(principal, null, principal.getAuthorities()));
                    } catch (MessagingException e) {
                        throw e;
                    } catch (Exception e) {
                        throw new MessagingException("Invalid token");
                    }
                }
                return message;
            }
        });
    }
}
