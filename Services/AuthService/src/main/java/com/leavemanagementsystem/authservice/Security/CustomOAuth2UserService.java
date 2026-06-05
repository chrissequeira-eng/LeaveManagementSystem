package com.leavemanagementsystem.authservice.Security;

import com.leavemanagementsystem.authservice.Entity.User;
import com.leavemanagementsystem.authservice.Repository.UserRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.oauth2.client.userinfo.DefaultOAuth2UserService;
import org.springframework.security.oauth2.client.userinfo.OAuth2UserRequest;
import org.springframework.security.oauth2.client.userinfo.OAuth2UserService;
import org.springframework.security.oauth2.core.OAuth2AuthenticationException;
import org.springframework.security.oauth2.core.user.DefaultOAuth2User;
import org.springframework.security.oauth2.core.user.OAuth2User;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
@RequiredArgsConstructor
public class CustomOAuth2UserService implements OAuth2UserService<OAuth2UserRequest, OAuth2User> {

    private final UserRepository userRepository;
    private final DefaultOAuth2UserService delegate = new DefaultOAuth2UserService();

    @Override
    @Transactional
    public OAuth2User loadUser(OAuth2UserRequest userRequest) throws OAuth2AuthenticationException {
        OAuth2User oauth2User = delegate.loadUser(userRequest);

        String googleId = oauth2User.getAttribute("sub");
        String email = oauth2User.getAttribute("email");

        if (email == null || email.isBlank()) {
            throw new OAuth2AuthenticationException("Google account email is not available");
        }

        User user = userRepository.findByGoogleId(googleId)
                .or(() -> userRepository.findByEmail(email))
                .map(existing -> linkGoogleAccount(existing, googleId))
                .orElseGet(() -> createGoogleUser(googleId, email));

        return new DefaultOAuth2User(
                List.of(new SimpleGrantedAuthority(user.getRoles())),
                oauth2User.getAttributes(),
                "email"
        );
    }

    private User linkGoogleAccount(User user, String googleId) {
        if (user.getGoogleId() == null) {
            user.setGoogleId(googleId);
            return userRepository.save(user);
        }
        return user;
    }

    private User createGoogleUser(String googleId, String email) {
        User user = new User();
        user.setEmail(email);
        user.setGoogleId(googleId);
        user.setRoles("ROLE_USER");
        user.setEnabled(true);
        return userRepository.save(user);
    }
}
