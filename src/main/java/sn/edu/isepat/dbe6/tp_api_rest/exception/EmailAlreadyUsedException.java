package sn.edu.isepat.dbe6.tp_api_rest.exception;

public class EmailAlreadyUsedException extends RuntimeException {

    public EmailAlreadyUsedException(String email) {
        super("L'email " + email + " est déjà utilisé");
    }
}