package sn.edu.isepat.dbe6.tp_api_rest;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.boot.context.properties.ConfigurationPropertiesScan;

import sn.edu.isepat.dbe6.tp_api_rest.config.VerificationSecrets;

@SpringBootApplication
@ConfigurationPropertiesScan
public class TpApiRestApplication {

    public static void main(String[] args) {
        VerificationSecrets.verifier();
        SpringApplication.run(TpApiRestApplication.class, args);
    }
}