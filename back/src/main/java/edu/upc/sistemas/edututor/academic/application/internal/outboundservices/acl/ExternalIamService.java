package edu.upc.sistemas.edututor.academic.application.internal.outboundservices.acl;

import edu.upc.sistemas.edututor.iam.interfaces.acl.IamContextFacade;
import edu.upc.sistemas.edututor.iam.interfaces.acl.UsuarioInfo;
import org.springframework.stereotype.Service;

import java.util.Collection;
import java.util.Map;
import java.util.Optional;

/**
 * Acceso de academic a los datos de usuario de IAM.
 */
@Service
public class ExternalIamService {

    private final IamContextFacade iamContextFacade;

    public ExternalIamService(IamContextFacade iamContextFacade) {
        this.iamContextFacade = iamContextFacade;
    }

    public Optional<UsuarioInfo> fetchUsuario(Long usuarioId) {
        return iamContextFacade.fetchUsuarioById(usuarioId);
    }

    public Map<Long, UsuarioInfo> fetchUsuarios(Collection<Long> usuarioIds) {
        return iamContextFacade.fetchUsuariosByIds(usuarioIds);
    }
}
