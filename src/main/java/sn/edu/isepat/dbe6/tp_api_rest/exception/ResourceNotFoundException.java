package sn.edu.isepat.dbe6.tp_api_rest.exception;

public class ResourceNotFoundException extends RuntimeException {

    public ResourceNotFoundException(String ressource, Long id) {
        super(ressource + " introuvable avec l'id " + id);
    }
}