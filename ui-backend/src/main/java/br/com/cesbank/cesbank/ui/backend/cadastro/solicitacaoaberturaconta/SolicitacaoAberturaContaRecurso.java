package br.com.cesbank.cesbank.ui.backend.cadastro.solicitacaoaberturaconta;

import br.com.cesbank.cesbank.dominio.cadastro.cliente.*;
import br.com.cesbank.cesbank.dominio.cadastro.solicitacaoaberturaconta.*;
import br.com.cesbank.cesbank.dominio.cadastro.solicitacaoaberturaconta.spi.IReferenciasCadastrais;
import java.time.*;
import java.util.*;
import org.apache.commons.lang3.Validate;

public final class SolicitacaoAberturaContaRecurso {
  private SolicitacaoAberturaContaRecurso() {}

  public record EnderecoEnvio(
      String logradouro, String bairro, String municipio, String uf, String cep) {
    public EnderecoEnvio {
      Validate.notBlank(logradouro, "Rua obrigatória");
      Validate.notBlank(bairro, "Bairro obrigatório");
      Validate.notBlank(municipio, "Município obrigatório");
      Validate.notBlank(uf, "UF obrigatória");
      Validate.matchesPattern(Objects.requireNonNull(cep), "[0-9]{8}", "CEP inválido");
    }

    public Endereco paraDominio(IReferenciasCadastrais referencias) {
      return new Endereco(
          logradouro, bairro, municipio, uf, cep, referencias.codigoIbgePara(cep, municipio, uf));
    }
  }

  public record Envio(
      String requisicao,
      String cpf,
      String nomeCivil,
      Optional<String> nomeSocial,
      LocalDate nascimento,
      EnderecoEnvio endereco,
      List<Contato> contatos,
      QualificacaoCliente qualificacao,
      List<DocumentoCadastral> documentos,
      boolean aceitouTermos,
      boolean aceitouPrivacidade,
      String versaoTermos,
      String versaoPrivacidade,
      TipoContaSolicitada tipoConta,
      SubtipoContaSolicitada subtipoConta,
      @org.jspecify.annotations.Nullable List<String> cpfsCotitulares) {
    public Envio {
      Objects.requireNonNull(requisicao);
      Objects.requireNonNull(cpf);
      Objects.requireNonNull(nomeCivil);
      Objects.requireNonNull(nomeSocial);
      Objects.requireNonNull(nascimento);
      Objects.requireNonNull(endereco);
      contatos = List.copyOf(contatos);
      Objects.requireNonNull(qualificacao);
      documentos = List.copyOf(documentos);
      Objects.requireNonNull(versaoTermos);
      Objects.requireNonNull(versaoPrivacidade);
      Objects.requireNonNull(tipoConta);
      Objects.requireNonNull(subtipoConta);
    }

    public SolicitacaoAberturaConta paraDominio(
        Instant instante, String origem, IReferenciasCadastrais referencias) {
      Validate.isTrue(
          aceitouTermos && aceitouPrivacidade, "Aceite dos termos e da privacidade obrigatório");
      var cliente =
          new Cliente(
              Optional.empty(),
              new Cpf(cpf),
              nomeCivil,
              nomeSocial,
              nascimento,
              instante.atZone(ZoneId.of("America/Sao_Paulo")).toLocalDate(),
              endereco.paraDominio(referencias),
              contatos,
              qualificacao);
      return new SolicitacaoAberturaConta(
          Optional.empty(),
          requisicao,
          cliente,
          documentos,
          new AceiteTermos(versaoTermos, versaoPrivacidade, instante, origem),
          tipoConta,
          subtipoConta,
          SituacaoSolicitacao.EM_ANALISE,
          Optional.empty(),
          Optional.empty(),
          cpfsCotitulares == null ? List.of() : cpfsCotitulares,
          List.of());
    }
  }
}
