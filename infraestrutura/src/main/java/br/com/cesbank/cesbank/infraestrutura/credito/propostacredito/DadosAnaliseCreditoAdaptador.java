package br.com.cesbank.cesbank.infraestrutura.credito.propostacredito;

import br.com.cesbank.cesbank.dominio.cadastro.cliente.*;
import br.com.cesbank.cesbank.dominio.cadastro.cliente.spi.IClienteRepositorio;
import br.com.cesbank.cesbank.dominio.cadastro.solicitacaoaberturaconta.spi.IValidacaoCadastral;
import br.com.cesbank.cesbank.dominio.credito.propostacredito.spi.IDadosAnaliseCredito;
import br.com.cesbank.cesbank.dominio.identidadeacesso.dadoscliente.DadosClienteServico;
import java.time.*;
import java.util.*;
import org.apache.commons.lang3.Validate;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Component;

@Component
public final class DadosAnaliseCreditoAdaptador implements IDadosAnaliseCredito {
  private final DadosClienteServico identidade;
  private final IClienteRepositorio clientes;
  private final IHistoricoMovimentacaoCreditoJpa historico;
  private final ParametrosCreditoAdaptador parametros;
  private final ObjectProvider<IValidacaoCadastral> validacao;
  private final Clock relogio;
  private final Optional<br.com.cesbank.cesbank.dominio.cadastro.cliente.spi.IVinculoAcessoCadastro>
      vinculos;

  public DadosAnaliseCreditoAdaptador(
      DadosClienteServico identidade,
      IClienteRepositorio clientes,
      IHistoricoMovimentacaoCreditoJpa historico,
      ParametrosCreditoAdaptador parametros,
      ObjectProvider<IValidacaoCadastral> validacao) {
    this(identidade, clientes, historico, parametros, validacao, Clock.systemUTC());
  }

  @Autowired
  public DadosAnaliseCreditoAdaptador(
      DadosClienteServico identidade,
      IClienteRepositorio clientes,
      IHistoricoMovimentacaoCreditoJpa historico,
      ParametrosCreditoAdaptador parametros,
      ObjectProvider<IValidacaoCadastral> validacao,
      br.com.cesbank.cesbank.dominio.cadastro.cliente.spi.IVinculoAcessoCadastro vinculos) {
    this(
        identidade,
        clientes,
        historico,
        parametros,
        validacao,
        Clock.systemUTC(),
        Optional.of(vinculos));
  }

  public DadosAnaliseCreditoAdaptador(
      DadosClienteServico identidade,
      IClienteRepositorio clientes,
      IHistoricoMovimentacaoCreditoJpa historico,
      ParametrosCreditoAdaptador parametros,
      ObjectProvider<IValidacaoCadastral> validacao,
      Clock relogio) {
    this(identidade, clientes, historico, parametros, validacao, relogio, Optional.empty());
  }

  private DadosAnaliseCreditoAdaptador(
      DadosClienteServico identidade,
      IClienteRepositorio clientes,
      IHistoricoMovimentacaoCreditoJpa historico,
      ParametrosCreditoAdaptador parametros,
      ObjectProvider<IValidacaoCadastral> validacao,
      Clock relogio,
      Optional<br.com.cesbank.cesbank.dominio.cadastro.cliente.spi.IVinculoAcessoCadastro>
          vinculos) {
    this.identidade = Objects.requireNonNull(identidade);
    this.clientes = Objects.requireNonNull(clientes);
    this.historico = Objects.requireNonNull(historico);
    this.parametros = Objects.requireNonNull(parametros);
    this.validacao = Objects.requireNonNull(validacao);
    this.relogio = Objects.requireNonNull(relogio);
    this.vinculos = Objects.requireNonNull(vinculos);
  }

  public Dados consultar(String cliente) {
    Validate.notBlank(cliente, "Cliente obrigatório");
    Cpf cpf;
    Cliente cadastrado;
    try {
      if (vinculos.isPresent() && vinculos.orElseThrow().possuiCliente(cliente)) {
        cadastrado = clientes.buscarPorIdentificador(new ClienteIdentificador(cliente));
        cpf = cadastrado.getCpf();
      } else {
        cpf = new Cpf(identidade.consultar(cliente).getCpf());
        cadastrado = clientes.buscarPorCpf(cpf);
      }
    } catch (NoSuchElementException e) {
      throw new IllegalStateException(
          "Integração pendente: vínculo entre sessão e cadastro do cliente", e);
    }
    var fonte = validacao.getIfAvailable();
    if (fonte == null)
      throw new IllegalStateException("Integração pendente: fonte de restrições cadastrais");
    var restricoes =
        Objects.requireNonNull(fonte.restricoes(cpf), "Fonte de restrições não respondeu");
    var criterio = parametros.criterios();
    var agora = relogio.instant();
    return new Dados(
        cadastrado.getQualificacao().renda().mensalizada(),
        criterio.media(
            historico.totalCreditos(cliente, criterio.inicio(agora), criterio.fim(agora))),
        restricoes);
  }
}
