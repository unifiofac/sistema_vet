package br.edu.vet.vetbackend.seguranca;

import br.edu.vet.vetbackend.entidades.Auditoria;
import br.edu.vet.vetbackend.repositorios.AuditoriaRepository;
import br.edu.vet.vetbackend.servicos.AgendaRegras;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.util.Set;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Component;
import org.springframework.web.servlet.HandlerInterceptor;

@Component
public class AuditoriaInterceptor implements HandlerInterceptor {

    private static final Logger LOG = LoggerFactory.getLogger(AuditoriaInterceptor.class);
    private static final Set<String> METODOS = Set.of("POST", "PUT", "DELETE");

    private final AuditoriaRepository repository;

    public AuditoriaInterceptor(AuditoriaRepository repository) {
        this.repository = repository;
    }

    @Override
    public void afterCompletion(HttpServletRequest request, HttpServletResponse response, Object handler, Exception ex) {
        String caminho = request.getRequestURI();
        if (!METODOS.contains(request.getMethod()) || caminho.startsWith("/api/auth/login") || caminho.startsWith("/api/ia")) {
            return;
        }
        try {
            Auditoria registro = new Auditoria();
            registro.setQuando(AgendaRegras.agora());
            registro.setUsuario(identificar(SecurityContextHolder.getContext().getAuthentication()));
            registro.setMetodo(request.getMethod());
            registro.setCaminho(caminho.length() > 200 ? caminho.substring(0, 200) : caminho);
            registro.setStatus(response.getStatus());
            repository.save(registro);
        } catch (RuntimeException e) {
            LOG.warn("Não foi possível gravar o registro de auditoria: {}", e.getMessage());
        }
    }

    private String identificar(Authentication auth) {
        if (auth == null || !auth.isAuthenticated() || auth.getAuthorities().isEmpty()) {
            return "anônimo";
        }
        String tipo = auth.getAuthorities().iterator().next().getAuthority().replace("ROLE_", "").toLowerCase();
        return tipo + " #" + auth.getName();
    }
}
