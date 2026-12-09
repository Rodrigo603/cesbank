package br.com.cesbank.cesbank.ui.backend.seguranca;

import br.com.cesbank.cesbank.dominio.operacoesbancarias.contabancaria.spi.IContextoDebitoConjunto;
import dev.sauloaraujo.d5.framework.dominio.spi.ISegurancaServico;
import java.nio.charset.StandardCharsets;
import java.security.*;
import java.util.*;
import org.springframework.stereotype.Component;
import org.springframework.web.context.request.*;
import org.springframework.web.util.ContentCachingRequestWrapper;

@Component
public class ContextoDebitoConjunto implements IContextoDebitoConjunto {
  private final ISegurancaServico seguranca;

  public ContextoDebitoConjunto(ISegurancaServico seguranca) {
    this.seguranca = Objects.requireNonNull(seguranca);
  }

  @Override
  public Optional<Contexto> atual() {
    if (!(RequestContextHolder.getRequestAttributes()
        instanceof ServletRequestAttributes atributos)) return Optional.empty();
    var request = atributos.getRequest();
    // Acionamentos de rotinas preservam a referência estável usada também pelo agendador.
    if (request.getRequestURI().endsWith("/processar-vencimentos")
        || request.getRequestURI().startsWith("/backend/demonstracao/relogio"))
      return Optional.empty();
    var token = request.getHeader("X-Operacao-Conjunta");
    if (token == null)
      throw new IllegalArgumentException(
          "Repita a operação com um identificador de aprovação conjunta");
    var uuid = UUID.fromString(token);
    if (uuid.version() != 4)
      throw new IllegalArgumentException("Identificador da operação inválido");
    if (!(request instanceof ContentCachingRequestWrapper cache))
      throw new IllegalStateException("Contexto de aprovação indisponível");
    var contador = (Integer) request.getAttribute("debitoConjuntoContador");
    int indice = contador == null ? 0 : contador;
    request.setAttribute("debitoConjuntoContador", indice + 1);
    var caminho =
        request.getRequestURI()
            + Optional.ofNullable(request.getQueryString()).map(q -> "?" + q).orElse("");
    try {
      var resumo =
          request.getMethod()
              + "|"
              + caminho
              + "|"
              + new String(cache.getContentAsByteArray(), StandardCharsets.UTF_8);
      var assinatura =
          HexFormat.of()
              .formatHex(
                  MessageDigest.getInstance("SHA-256")
                      .digest(resumo.getBytes(StandardCharsets.UTF_8)));
      return Optional.of(
          new Contexto(uuid + ":" + indice, assinatura, seguranca.getUsuario(), caminho));
    } catch (NoSuchAlgorithmException e) {
      throw new IllegalStateException(e);
    }
  }
}
