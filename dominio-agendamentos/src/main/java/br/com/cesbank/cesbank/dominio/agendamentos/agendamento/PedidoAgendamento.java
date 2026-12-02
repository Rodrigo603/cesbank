package br.com.cesbank.cesbank.dominio.agendamentos.agendamento;

import br.com.cesbank.cesbank.dominio.agendamentos.ocorrenciaexecucao.*;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.*;
import org.apache.commons.lang3.Validate;

public record PedidoAgendamento(
    String requisicao,
    String conta,
    TipoPagamento tipo,
    String destino,
    BigDecimal valor,
    LocalDate data,
    Frequencia frequencia,
    Optional<Integer> quantidade,
    Optional<LocalDate> fim,
    boolean diaUtilAnterior)
    implements dev.sauloaraujo.d5.framework.dominio.IObjetoValor {
  public PedidoAgendamento {
    requisicao = UUID.fromString(Objects.requireNonNull(requisicao)).toString();
    Validate.notBlank(conta, "Conta obrigatória");
    Objects.requireNonNull(tipo);
    Objects.requireNonNull(destino);
    Objects.requireNonNull(valor);
    Objects.requireNonNull(data);
    Objects.requireNonNull(frequencia);
    Objects.requireNonNull(quantidade);
    Objects.requireNonNull(fim);
  }

  public RegraRecorrencia regra() {
    return new RegraRecorrencia(data, frequencia, quantidade, fim, diaUtilAnterior);
  }

  public DadosPagamento pagamento() {
    return new DadosPagamento(tipo, destino, valor);
  }

  public String assinatura() {
    var campos =
        List.of(
            conta,
            tipo.name(),
            destino,
            pagamento().valor().toPlainString(),
            data.toString(),
            frequencia.name(),
            quantidade.map(Object::toString).orElse(""),
            fim.map(Object::toString).orElse(""),
            Boolean.toString(diaUtilAnterior));
    String canonico =
        campos.stream()
            .map(s -> s.length() + ":" + s)
            .collect(java.util.stream.Collectors.joining());
    try {
      return HexFormat.of()
          .formatHex(
              java.security.MessageDigest.getInstance("SHA-256")
                  .digest(canonico.getBytes(java.nio.charset.StandardCharsets.UTF_8)));
    } catch (java.security.NoSuchAlgorithmException e) {
      throw new IllegalStateException("SHA-256 indisponível", e);
    }
  }
}
