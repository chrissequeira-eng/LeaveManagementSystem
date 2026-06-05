package com.leavemanagementsystem.authservice;

import com.leavemanagementsystem.authservice.Config.OAuth2Properties;
import com.leavemanagementsystem.authservice.Config.AuthCookieProperties;
import com.leavemanagementsystem.authservice.Config.JwtProperties;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.boot.context.properties.EnableConfigurationProperties;

@SpringBootApplication
@EnableConfigurationProperties({
        OAuth2Properties.class,
        AuthCookieProperties.class,
        JwtProperties.class
})
public class AuthServiceApplication {

    public static void main(String[] args) {
        SpringApplication.run(AuthServiceApplication.class, args);
    }

}
