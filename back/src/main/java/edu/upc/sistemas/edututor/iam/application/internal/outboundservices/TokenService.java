package edu.upc.sistemas.edututor.iam.application.internal.outboundservices;

import edu.upc.sistemas.edututor.iam.domain.model.aggregates.Usuario;

public interface TokenService {

    String generateToken(Usuario usuario);

    String getEmailFromToken(String token);

    boolean validateToken(String token);
}
