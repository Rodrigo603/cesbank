package br.com.cesbank.cesbank.aplicacao.cadastro.solicitacaoaberturaconta.spi;

import br.com.cesbank.cesbank.dominio.cadastro.cliente.*;
import br.com.cesbank.cesbank.dominio.cadastro.solicitacaoaberturaconta.*;
import br.com.cesbank.cesbank.dominio.cadastro.solicitacaoaberturaconta.spi.IReferenciasCadastrais.LimitesIniciais;
import java.math.BigDecimal;
import java.util.*;
import org.apache.commons.lang3.Validate;

/**
 * O provedor deve participar da transação do chamador, criar conta e aplicar limites atomicamente e
 * deduplicar pela referência. Não confirmar efeitos fora dessa transação. A implementação pertence
 * a operações bancárias; esta SPI é o contrato consumidor F5.
 */
public interface IAberturaContaIntegracao {
  record Pedido(
      String referencia,
      String cliente,
      TipoContaSolicitada tipo,
      SubtipoContaSolicitada subtipo,
      QualificacaoCliente qualificacao,
      LimitesIniciais limites,
      BigDecimal saldoInicial,
      List<String> titulares) {
    public Pedido(
        String referencia,
        String cliente,
        TipoContaSolicitada tipo,
        SubtipoContaSolicitada subtipo,
        QualificacaoCliente qualificacao,
        LimitesIniciais limites,
        BigDecimal saldoInicial) {
      this(
          referencia,
          cliente,
          tipo,
          subtipo,
          qualificacao,
          limites,
          saldoInicial,
          List.of(cliente));
    }

    public Pedido {
      Validate.notBlank(referencia, "Referência obrigatória");
      Validate.notBlank(cliente, "Cliente obrigatório");
      titulares = List.copyOf(titulares);
      Validate.isTrue(
          !titulares.isEmpty() && titulares.getFirst().equals(cliente),
          "Solicitante obrigatório entre os titulares");
      Validate.isTrue(
          titulares.stream().distinct().count() == titulares.size(), "Titular repetido");
      Validate.isTrue(
          subtipo == SubtipoContaSolicitada.INDIVIDUAL
              ? titulares.size() == 1
              : titulares.size() >= 2,
          "Quantidade de titulares incompatível");
      Objects.requireNonNull(tipo);
      Objects.requireNonNull(subtipo);
      Objects.requireNonNull(qualificacao);
      Objects.requireNonNull(limites);
      Validate.isTrue(saldoInicial.signum() == 0, "Saldo inicial deve ser zero");
    }
  }

  /** Retorna identificação da conta somente depois de confirmar a criação. */
  String abrir(Pedido pedido);
}
