package br.com.cesbank.cesbank.dominio.cadastro.cliente.spi;

import br.com.cesbank.cesbank.dominio.cadastro.cliente.*;
import br.com.cesbank.cesbank.dominio.cadastro.solicitacaoaberturaconta.spi.IReferenciasCadastrais.LimitesIniciais;
import java.util.Objects;

/** Consulta interna de leitura pelo ID cadastral, nunca pelo login da sessão. */
public interface IQualificacaoClienteConsulta {
  /** Sem cadastro disponível, lança IllegalStateException; não fornece faixa substituta. */
  QualificacaoVigente consultar(ClienteIdentificador cliente);

  /** Valores da política cadastral vigente; a conversão para tetos e carência pertence à F7. */
  record QualificacaoVigente(QualificacaoCliente qualificacao, LimitesIniciais limites) {
    public QualificacaoVigente {
      Objects.requireNonNull(qualificacao);
      Objects.requireNonNull(limites);
    }
  }
}
