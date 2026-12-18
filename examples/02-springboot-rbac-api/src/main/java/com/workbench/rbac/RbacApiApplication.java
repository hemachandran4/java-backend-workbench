package com.workbench.rbac;

import com.workbench.rbac.config.JwtProperties;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.boot.context.properties.EnableConfigurationProperties;

@SpringBootApplication
@EnableConfigurationProperties(JwtProperties.class)
public class RbacApiApplication {

    public static void main(String[] args) {
        SpringApplication.run(RbacApiApplication.class, args);
    }
}
