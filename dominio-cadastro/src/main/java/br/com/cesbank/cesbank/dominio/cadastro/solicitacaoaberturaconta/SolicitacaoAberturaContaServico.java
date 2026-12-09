package br.com.cesbank.cesbank.dominio.cadastro.solicitacaoaberturaconta;

import br.com.cesbank.cesbank.dominio.cadastro.solicitacaoaberturaconta.spi.*;
import dev.sauloaraujo.d5.framework.dominio.impl.*;
import dev.sauloaraujo.d5.framework.dominio.spi.ISegurancaServico;
import java.util.*;
import org.apache.commons.lang3.Validate;

public final class SolicitacaoAberturaContaServico
    extends AgregadoServicoAbstrato<
        SolicitacaoAberturaContaIdentificador,
        SolicitacaoAberturaConta,
        AgregadoAutorizacoes<SolicitacaoAberturaConta>> {
  public static final String IDENTIFICADOR_INEXISTENTE_MODELO =
      "SolicitacaoAberturaConta inexistente: %s";
  private final ISolicitacaoAberturaContaRepositorio repositorio;

  public SolicitacaoAberturaContaServico(
      ISegurancaServico seguranca, ISolicitacaoAberturaContaRepositorio repositorio) {
    super(
        seguranca,
        repositorio,
        "SolicitacaoAberturaConta existente: %s",
        IDENTIFICADOR_INEXISTENTE_MODELO);
    this.repositorio = Objects.requireNonNull(repositorio);
  }

  @Override
  public AgregadoAutorizacoes<SolicitacaoAberturaConta> criarAutorizacoes(
      Optional<SolicitacaoAberturaContaIdentificador> identificador) {
    Objects.requireNonNull(identificador);
    boolean permitido;
    try {
      permitido =
          getSegurancaServico().possuiAutorizacao("USUARIO")
              || getSegurancaServico().possuiAutorizacao("ADMINISTRADOR");
    } catch (dev.sauloaraujo.d5.framework.dominio.spi.NaoAutenticadoExcecao e) {
      permitido = false;
    }
    return new AutorizacoesAberturaConta(
        permitido, permitido && getSegurancaServico().possuiAutorizacao("ADMINISTRADOR"));
  }

  @Override
  protected void validarInclusao(SolicitacaoAberturaConta agregado) {
    Validate.isTrue(agregado.getIdentificador().isEmpty(), "Identificador gerado na inclusão");
  }

  public DecisaoCadastro analisar(
      SolicitacaoAberturaConta s,
      IReferenciasCadastrais referencias,
      IValidacaoCadastral validacao,
      boolean cpfExistente,
      java.time.Instant instante) {
    Objects.requireNonNull(s);
    Objects.requireNonNull(instante);
    Objects.requireNonNull(referencias);
    Objects.requireNonNull(validacao);
    Validate.validState(s.getSituacao() == SituacaoSolicitacao.EM_ANALISE, "Solicitação encerrada");
    var c = s.criarCliente();
    var refs = referencias.vigentes();
    String motivo = "Cadastro aprovado", criterio = "todos";
    if (cpfExistente) {
      motivo = "CPF já cadastrado";
      criterio = "cpf";
    } else if (!referencias.enderecoCompativel(c.getEndereco())) {
      motivo = "Endereço incompatível";
      criterio = "endereco";
    } else if (refs.ocupacoes().stream()
        .noneMatch(o -> o.codigo().equals(c.getQualificacao().ocupacao()))) {
      motivo = "Ocupação inválida";
      criterio = "ocupacao";
    } else if (!refs.versaoTermos().equals(s.getAceite().versaoTermos())
        || !refs.versaoPrivacidade().equals(s.getAceite().versaoPrivacidade())) {
      motivo = "Consentimento desatualizado";
      criterio = "consentimento";
    } else if (s.getAceite().instante().isAfter(instante)) {
      motivo = "Consentimento futuro";
      criterio = "consentimento";
    } else if (!s.getDocumentos().stream()
        .map(DocumentoCadastral::tipo)
        .collect(java.util.stream.Collectors.toSet())
        .containsAll(refs.documentosObrigatorios())) {
      motivo = "Documento obrigatório ausente";
      criterio = "documentos";
    } else if (s.getDocumentos().stream()
        .anyMatch(d -> d.validade().isBefore(s.criarCliente().getDataCadastro()))) {
      motivo = "Documento vencido";
      criterio = "documentos";
    } else if (s.getDocumentos().stream()
        .anyMatch(d ->
            !d.cpf().equals(c.getCpf().toString())
                || !validacao.documentoCompativel(d, c.getCpf()))) {
      motivo = "Documento incompatível";
      criterio = "documentos";
    } else if (!validacao.restricoes(c.getCpf()).isEmpty()) {
      motivo = "Restrição cadastral";
      criterio = "restricoes";
    }
    var decisao = new DecisaoCadastro(criterio.equals("todos"), motivo, criterio, instante);
    s.decidir(decisao);
    return decisao;
  }
}
