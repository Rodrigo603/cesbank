package br.com.cesbank.cesbank.dominio.operacoesbancarias.contabancaria;

import br.com.cesbank.cesbank.dominio.Autorizacao;
import br.com.cesbank.cesbank.dominio.operacoesbancarias.contabancaria.spi.*;
import dev.sauloaraujo.d5.framework.dominio.impl.AgregadoServicoAbstrato;
import dev.sauloaraujo.d5.framework.dominio.spi.ISegurancaServico;
import java.security.SecureRandom;
import java.util.*;
import java.util.random.RandomGenerator;
import org.apache.commons.lang3.Validate;

public final class ContaBancariaServico
    extends AgregadoServicoAbstrato<
        ContaBancariaIdentificador, ContaBancaria, ContaBancariaAutorizacoes> {
  public static final String IDENTIFICADOR_INEXISTENTE_MODELO = "Conta bancária inexistente: %s";
  public static final int TENTATIVAS_NUMERO = 10;
  public static final int DIGITOS_NUMERO = 10;
  private final RandomGenerator aleatorio = new SecureRandom();
  private final IContaBancariaRepositorio contas;
  private final Optional<IClienteOperacoesConsulta> identidade;

  public ContaBancariaServico(
      ISegurancaServico seguranca,
      IContaBancariaRepositorio contas,
      Optional<IClienteOperacoesConsulta> identidade) {
    super(seguranca, contas, "Conta bancária existente: %s", IDENTIFICADOR_INEXISTENTE_MODELO);
    this.contas = Objects.requireNonNull(contas);
    this.identidade = Objects.requireNonNull(identidade);
  }

  public String clienteAutenticado() {
    return IClienteOperacoesConsulta.exigir(identidade);
  }

  @Override
  public ContaBancariaAutorizacoes criarAutorizacoes(Optional<ContaBancariaIdentificador> id) {
    Objects.requireNonNull(id);
    boolean permitido =
        getSegurancaServico().possuiAutorizacao(Autorizacao.USUARIO.name())
            || getSegurancaServico().possuiAutorizacao(Autorizacao.ADMINISTRADOR.name());
    if (permitido && id.isPresent()) {
      var conta = contas.buscarPorIdentificador(id.orElseThrow());
      if (!conta.pertenceAo(clienteAutenticado()))
        throw new NoSuchElementException("Conta bancária inexistente");
    }
    return new ContaBancariaAutorizacoes(permitido);
  }

  public void configurarLimites(ContaBancariaIdentificador id, LimitesTransferencia limites) {
    Objects.requireNonNull(id);
    Objects.requireNonNull(limites);
    validarAutorizacao(Optional.of(id), ContaBancariaAutorizacoes::getConfigurarLimites);
    contas.bloquear(id);
    var conta = contas.buscarPorIdentificador(id);
    conta.configurarLimites(limites);
    contas.alterar(conta);
  }

  public LimitesTransferencia tetos() {
    return LimitesTransferencia.maximos();
  }

  public ContaBancaria abrir(
      String referencia,
      String cliente,
      TipoConta tipoConta,
      Titular titular,
      LimitesTransferencia limites) {
    return abrir(
        referencia,
        cliente,
        tipoConta,
        titular,
        limites,
        SubtipoConta.INDIVIDUAL,
        List.of(new TitularConta(cliente, titular)));
  }

  public ContaBancaria abrir(
      String referencia,
      String cliente,
      TipoConta tipoConta,
      Titular titular,
      LimitesTransferencia limites,
      SubtipoConta subtipo,
      List<TitularConta> titulares) {
    Validate.notBlank(referencia, "Referência de abertura obrigatória");
    Validate.notBlank(cliente, "Cliente obrigatório");
    Objects.requireNonNull(tipoConta);
    Objects.requireNonNull(titular);
    Objects.requireNonNull(limites);
    if (contas.existePorReferenciaAbertura(referencia)) {
      var existente = contas.buscarPorReferenciaAbertura(referencia);
      Validate.validState(
          existente.getCliente().equals(cliente)
              && existente.getSubtipo() == subtipo
              && (subtipo == SubtipoConta.INDIVIDUAL
                  || (existente.getTipoConta() == tipoConta
                      && existente
                          .clientesTitulares()
                          .equals(
                              titulares.stream()
                                  .map(TitularConta::cliente)
                                  .collect(java.util.stream.Collectors.toSet())))),
          "Referência de abertura usada com outros dados");
      return existente;
    }
    for (int i = 0; i < TENTATIVAS_NUMERO; i++) {
      var dados = DadosBancarios.cesbank(ContaBancaria.AGENCIA_PADRAO, gerarNumero());
      if (!contas.existePorDadosBancarios(dados))
        return contas.incluir(
            new ContaBancaria(
                Optional.empty(),
                cliente,
                dados,
                tipoConta,
                titular,
                true,
                Dinheiro.zero(Dinheiro.REAL),
                Dinheiro.zero(Dinheiro.REAL),
                limites,
                Optional.of(referencia),
                subtipo,
                titulares));
    }
    throw new IllegalStateException("Não foi possível gerar número de conta único");
  }

  private String gerarNumero() {
    var numero = new StringBuilder(DIGITOS_NUMERO);
    numero.append(1 + aleatorio.nextInt(9));
    for (int i = 1; i < DIGITOS_NUMERO; i++) numero.append(aleatorio.nextInt(10));
    return numero.toString();
  }
}
