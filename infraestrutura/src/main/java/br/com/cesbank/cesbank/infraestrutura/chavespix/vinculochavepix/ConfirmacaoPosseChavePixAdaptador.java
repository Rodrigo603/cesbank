package br.com.cesbank.cesbank.infraestrutura.chavespix.vinculochavepix;

import br.com.cesbank.cesbank.dominio.chavespix.vinculochavepix.DesafioConfirmacao;
import br.com.cesbank.cesbank.dominio.chavespix.vinculochavepix.spi.IConfirmacaoPosseChavePix;
import br.com.cesbank.cesbank.dominio.contestacoes.contestacao.spi.INotificadorCliente;
import dev.sauloaraujo.d5.framework.dominio.spi.ISegurancaServico;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.SecureRandom;
import java.time.Instant;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.util.Base64;
import java.util.Objects;
import java.util.UUID;
import org.springframework.stereotype.Component;

@Component
public final class ConfirmacaoPosseChavePixAdaptador implements IConfirmacaoPosseChavePix {
  private static final SecureRandom ALEATORIO = new SecureRandom();
  private static final DateTimeFormatter HORA = DateTimeFormatter.ofPattern("HH:mm").withZone(ZoneId.of("America/Sao_Paulo"));
  private final ICodigoConfirmacaoChavePixRepositorioJpa codigos;
  private final INotificadorCliente notificador;
  private final ISegurancaServico seguranca;

  public ConfirmacaoPosseChavePixAdaptador(ICodigoConfirmacaoChavePixRepositorioJpa codigos, INotificadorCliente notificador, ISegurancaServico seguranca) {
    this.codigos = Objects.requireNonNull(codigos);
    this.notificador = Objects.requireNonNull(notificador);
    this.seguranca = Objects.requireNonNull(seguranca);
  }

  @Override
  public DesafioConfirmacao emitir(String contato, String requestId) {
    return novo(contato);
  }

  @Override
  public boolean confirmar(String desafio, String codigo, Instant instante) {
    var registro = codigos.findByDesafioAndEncerradoFalse(desafio).orElse(null);
    if (registro == null || instante.isAfter(registro.getExpiraEm())) return false;
    var informado = resumir(codigo.strip(), registro.getSal());
    if (!MessageDigest.isEqual(informado.getBytes(StandardCharsets.US_ASCII), registro.getResumo().getBytes(StandardCharsets.US_ASCII))) {
      registro.falhar();
      codigos.save(registro);
      return false;
    }
    registro.encerrar();
    codigos.save(registro);
    return true;
  }

  @Override
  public DesafioConfirmacao reenviar(String desafio, String requestId) {
    var anterior = codigos.findByDesafioAndEncerradoFalse(desafio).orElseThrow();
    anterior.encerrar();
    codigos.save(anterior);
    return novo(anterior.getContato());
  }

  private DesafioConfirmacao novo(String contato) {
    var agora = Instant.now();
    var expira = agora.plusSeconds(300);
    var desafio = UUID.randomUUID().toString();
    var codigo = String.format("%06d", ALEATORIO.nextInt(1_000_000));
    byte[] bytes = new byte[16];
    ALEATORIO.nextBytes(bytes);
    var sal = Base64.getEncoder().encodeToString(bytes);
    codigos.save(new CodigoConfirmacaoChavePixJpa(desafio, resumir(codigo, sal), sal, contato, agora, expira));
    notificador.notificar(seguranca.getUsuario(), "Código para confirmar a chave Pix (" + mascarar(contato) + "): " + codigo + ". Válido até " + HORA.format(expira) + ".", java.time.LocalDateTime.ofInstant(agora, ZoneId.of("America/Sao_Paulo")));
    return new DesafioConfirmacao(desafio, expira);
  }

  private static String mascarar(String valor) {
    return valor.length() <= 4 ? "****" : valor.substring(0, 2) + "***" + valor.substring(valor.length() - 2);
  }

  private static String resumir(String codigo, String sal) {
    try {
      var resumo = MessageDigest.getInstance("SHA-256");
      resumo.update(sal.getBytes(StandardCharsets.UTF_8));
      resumo.update(codigo.getBytes(StandardCharsets.UTF_8));
      return Base64.getEncoder().encodeToString(resumo.digest());
    } catch (Exception erro) {
      throw new IllegalStateException("SHA-256 indisponível", erro);
    }
  }
}
