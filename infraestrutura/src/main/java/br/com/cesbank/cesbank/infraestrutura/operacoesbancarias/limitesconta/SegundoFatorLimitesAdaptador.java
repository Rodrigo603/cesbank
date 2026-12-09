package br.com.cesbank.cesbank.infraestrutura.operacoesbancarias.limitesconta;

import br.com.cesbank.cesbank.dominio.contestacoes.contestacao.spi.INotificadorCliente;
import br.com.cesbank.cesbank.dominio.operacoesbancarias.limitesconta.ConfirmacaoSegundoFator;
import br.com.cesbank.cesbank.dominio.operacoesbancarias.limitesconta.spi.IEmissaoSegundoFatorLimites;
import br.com.cesbank.cesbank.dominio.operacoesbancarias.limitesconta.spi.ISegundoFatorLimites;
import dev.sauloaraujo.d5.framework.dominio.spi.ISegurancaServico;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.security.SecureRandom;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.Base64;
import java.util.Objects;
import org.apache.commons.lang3.Validate;
import org.springframework.stereotype.Component;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.TransactionDefinition;
import org.springframework.transaction.support.TransactionTemplate;

@Component
public final class SegundoFatorLimitesAdaptador
    implements ISegundoFatorLimites, IEmissaoSegundoFatorLimites {
  public static final long VALIDADE_MINUTOS = 5;
  public static final int MAXIMO_TENTATIVAS = 5;
  private static final SecureRandom ALEATORIO = new SecureRandom();
  private static final DateTimeFormatter HORA = DateTimeFormatter.ofPattern("HH:mm");
  private final ICodigoSegundoFatorLimitesRepositorioJpa codigos;
  private final INotificadorCliente notificador;
  private final ISegurancaServico seguranca;
  private final TransactionTemplate transacaoIsolada;

  public SegundoFatorLimitesAdaptador(ICodigoSegundoFatorLimitesRepositorioJpa codigos,
      INotificadorCliente notificador, ISegurancaServico seguranca,
      PlatformTransactionManager gerenciador) {
    this.seguranca = Objects.requireNonNull(seguranca);
    this.codigos = Objects.requireNonNull(codigos);
    this.notificador = Objects.requireNonNull(notificador);
    this.transacaoIsolada = new TransactionTemplate(Objects.requireNonNull(gerenciador));
    this.transacaoIsolada.setPropagationBehavior(TransactionDefinition.PROPAGATION_REQUIRES_NEW);
  }

  @Override
  public void emitir(String cliente, LocalDateTime instante) {
    Validate.notBlank(cliente, "Cliente obrigatório");
    Objects.requireNonNull(instante);
    var abertos = codigos.findByClienteAndEncerradoFalse(cliente);
    abertos.forEach(CodigoSegundoFatorLimitesJpa::encerrar);
    codigos.saveAll(abertos);
    var codigo = String.format("%06d", ALEATORIO.nextInt(1_000_000));
    var bytes = new byte[16];
    ALEATORIO.nextBytes(bytes);
    var sal = Base64.getEncoder().encodeToString(bytes);
    var expiraEm = instante.plusMinutes(VALIDADE_MINUTOS);
    codigos.save(new CodigoSegundoFatorLimitesJpa(cliente, resumir(codigo, sal), sal, instante,
        expiraEm));
    notificador.notificar(seguranca.getUsuario(), "Código para confirmar a alteração de limites: " + codigo
        + ". Válido até " + HORA.format(expiraEm) + ". Não compartilhe este código.", instante);
  }

  @Override
  public ConfirmacaoSegundoFator verificar(String cliente, String codigo, LocalDateTime instante) {
    Validate.notBlank(cliente, "Cliente obrigatório");
    Objects.requireNonNull(codigo);
    Objects.requireNonNull(instante);
    var emitido = codigos.findFirstByClienteAndEncerradoFalseOrderByIdentificadorDesc(cliente)
        .orElseThrow(() -> new IllegalStateException(
            "Nenhum código de confirmação pendente. Solicite a alteração novamente."));
    var id = Objects.requireNonNull(emitido.getIdentificador());
    if (instante.isAfter(emitido.getExpiraEm())) {
      emIsolamento(id, CodigoSegundoFatorLimitesJpa::encerrar);
      throw new IllegalStateException(
          "Código de confirmação expirado. Solicite a alteração novamente.");
    }
    var informado = resumir(codigo.strip(), emitido.getSal());
    if (!MessageDigest.isEqual(informado.getBytes(StandardCharsets.US_ASCII),
        emitido.getResumo().getBytes(StandardCharsets.US_ASCII))) {
      emIsolamento(id, c -> c.registrarFalha(MAXIMO_TENTATIVAS));
      throw new IllegalArgumentException("Código de confirmação inválido");
    }
    emitido.encerrar();
    codigos.save(emitido);
    return new ConfirmacaoSegundoFator("LSF-" + id, instante);
  }

  private void emIsolamento(Long id, java.util.function.Consumer<CodigoSegundoFatorLimitesJpa> acao) {
    transacaoIsolada.executeWithoutResult(estado -> codigos.findById(id).ifPresent(c -> {
      acao.accept(c);
      codigos.save(c);
    }));
  }

  static String resumir(String codigo, String sal) {
    try {
      var resumo = MessageDigest.getInstance("SHA-256");
      resumo.update(sal.getBytes(StandardCharsets.UTF_8));
      resumo.update(codigo.getBytes(StandardCharsets.UTF_8));
      return Base64.getEncoder().encodeToString(resumo.digest());
    } catch (NoSuchAlgorithmException erro) {
      throw new IllegalStateException("SHA-256 indisponível", erro);
    }
  }
}
