package br.com.cesbank.cesbank.dominio.cadastro.solicitacaoaberturaconta.spi;

import br.com.cesbank.cesbank.dominio.cadastro.cliente.*;
import java.math.BigDecimal;
import java.util.*;
import org.apache.commons.lang3.Validate;

public interface IReferenciasCadastrais {
  record Ocupacao(String codigo, String descricao) {
    public Ocupacao {
      codigo = Validate.notBlank(codigo, "Código obrigatório");
      descricao = Validate.notBlank(descricao, "Descrição obrigatória");
    }
  }

  record Referencias(
      Set<String> documentosObrigatorios,
      Set<Ocupacao> ocupacoes,
      String versaoTermos,
      String versaoPrivacidade) {
    public Referencias {
      documentosObrigatorios = Set.copyOf(documentosObrigatorios);
      ocupacoes = Set.copyOf(ocupacoes);
      Validate.notBlank(versaoTermos, "Versão obrigatória");
      Validate.notBlank(versaoPrivacidade, "Versão obrigatória");
      Validate.isTrue(!documentosObrigatorios.isEmpty(), "Documentos obrigatórios não definidos");
    }
  }

  /**
   * Retrato da faixa para o pedido de abertura; não modela a configuração operacional de limites.
   */
  record LimitesIniciais(
      BigDecimal diario, BigDecimal noturno, BigDecimal porTransacao, BigDecimal saque) {
    public LimitesIniciais {
      for (var v : List.of(diario, noturno, porTransacao, saque))
        Validate.isTrue(v.signum() >= 0, "Limite negativo");
    }
  }

  Referencias vigentes();

  /** Resolve o município informado sem exigir código técnico no formulário do cliente. */
  String codigoIbgePara(String cep, String municipio, String uf);

  boolean enderecoCompativel(Endereco endereco);

  LimitesIniciais limitesPara(QualificacaoCliente qualificacao);
}
