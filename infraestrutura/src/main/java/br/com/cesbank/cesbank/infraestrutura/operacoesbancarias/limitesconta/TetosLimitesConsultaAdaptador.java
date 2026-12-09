package br.com.cesbank.cesbank.infraestrutura.operacoesbancarias.limitesconta;

import br.com.cesbank.cesbank.dominio.cadastro.cliente.ClienteIdentificador;
import br.com.cesbank.cesbank.dominio.cadastro.cliente.spi.IQualificacaoClienteConsulta;
import br.com.cesbank.cesbank.dominio.operacoesbancarias.contabancaria.Dinheiro;
import br.com.cesbank.cesbank.dominio.operacoesbancarias.limitesconta.ClienteLimites;
import br.com.cesbank.cesbank.dominio.operacoesbancarias.limitesconta.TetosLimites;
import br.com.cesbank.cesbank.dominio.operacoesbancarias.limitesconta.spi.ITetosLimitesConsulta;
import java.util.Objects;
import org.springframework.stereotype.Component;

/** Adapta a política cadastral publicada para o contrato de tetos da F7. */
@Component
public final class TetosLimitesConsultaAdaptador implements ITetosLimitesConsulta {
  private final IQualificacaoClienteConsulta qualificacoes;

  public TetosLimitesConsultaAdaptador(IQualificacaoClienteConsulta qualificacoes) {
    this.qualificacoes = Objects.requireNonNull(qualificacoes);
  }

  @Override
  public TetosLimites consultar(ClienteLimites cliente) {
    Objects.requireNonNull(cliente);
    var identificador = new ClienteIdentificador(cliente.identificador());
    var limites = qualificacoes.consultar(identificador).limites();
    return new TetosLimites(
        reais(limites.diario()),
        reais(limites.porTransacao()),
        reais(limites.noturno()),
        reais(limites.saque()));
  }

  @Override
  public long consultarCarenciaHoras(ClienteLimites cliente) {
    Objects.requireNonNull(cliente);
    throw new IllegalStateException(
        "Integração pendente: política de carência da F7 indisponível");
  }

  private static Dinheiro reais(java.math.BigDecimal valor) {
    return new Dinheiro(valor, Dinheiro.REAL);
  }
}
