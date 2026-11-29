package sn.edu.isepat.dbe6.tp_api_rest;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import sn.edu.isepat.dbe6.tp_api_rest.config.VerificationSecrets;

@SpringBootApplication
public class TpApiRestApplication {

    public static void main(String[] args) {
        VerificationSecrets.verifier();
        SpringApplication.run(TpApiRestApplication.class, args);
    }
}