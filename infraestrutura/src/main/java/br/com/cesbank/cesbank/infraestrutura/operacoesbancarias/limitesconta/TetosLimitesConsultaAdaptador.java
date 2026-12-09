package br.com.cesbank.cesbank.infraestrutura.operacoesbancarias.limitesconta;

import br.com.cesbank.cesbank.dominio.cadastro.cliente.spi.IQualificacaoClienteConsulta;
import br.com.cesbank.cesbank.dominio.operacoesbancarias.contabancaria.Dinheiro;
import br.com.cesbank.cesbank.dominio.operacoesbancarias.limitesconta.ClienteLimites;
import br.com.cesbank.cesbank.dominio.operacoesbancarias.limitesconta.TetosLimites;
import br.com.cesbank.cesbank.dominio.operacoesbancarias.limitesconta.spi.ITetosLimitesConsulta;
import br.com.cesbank.cesbank.infraestrutura.operacoesbancarias.contabancaria.ClienteCadastralContaAdaptador;
import java.util.Objects;
import org.springframework.stereotype.Component;

/** Adapta a política cadastral publicada para o contrato de tetos da F7. */
@Component
public final class TetosLimitesConsultaAdaptador implements ITetosLimitesConsulta {
  public static final long CARENCIA_AUMENTO_HORAS = 24;
  private final IQualificacaoClienteConsulta qualificacoes;
  private final ClienteCadastralContaAdaptador clientesCadastrais;

  public TetosLimitesConsultaAdaptador(IQualificacaoClienteConsulta qualificacoes,
      ClienteCadastralContaAdaptador clientesCadastrais) {
    this.qualificacoes = Objects.requireNonNull(qualificacoes);
    this.clientesCadastrais = Objects.requireNonNull(clientesCadastrais);
  }

  @Override
  public TetosLimites consultar(ClienteLimites cliente) {
    Objects.requireNonNull(cliente);
    var identificador = clientesCadastrais.resolver(cliente.identificador());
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
    return CARENCIA_AUMENTO_HORAS;
  }

  private static Dinheiro reais(java.math.BigDecimal valor) {
    return new Dinheiro(valor, Dinheiro.REAL);
  }
}
