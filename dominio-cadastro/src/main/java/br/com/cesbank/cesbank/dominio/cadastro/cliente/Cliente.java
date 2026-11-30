package br.com.cesbank.cesbank.dominio.cadastro.cliente;

import dev.sauloaraujo.d5.framework.dominio.IAgregado;
import java.time.LocalDate;
import java.util.*;
import org.apache.commons.lang3.Validate;

public final class Cliente implements IAgregado<ClienteIdentificador> {
  private final Optional<ClienteIdentificador> identificador;
  private final Cpf cpf;
  private final String nomeCivil;
  private final Optional<String> nomeSocial;
  private final LocalDate nascimento;
  private final LocalDate dataCadastro;
  private final Endereco endereco;
  private final List<Contato> contatos;
  private final QualificacaoCliente qualificacao;

  public Cliente(
      Optional<ClienteIdentificador> identificador,
      Cpf cpf,
      String nomeCivil,
      Optional<String> nomeSocial,
      LocalDate nascimento,
      LocalDate dataCadastro,
      Endereco endereco,
      List<Contato> contatos,
      QualificacaoCliente qualificacao) {
    this.identificador = Objects.requireNonNull(identificador);
    this.cpf = Objects.requireNonNull(cpf);
    this.nomeCivil = Validate.notBlank(nomeCivil, "Nome civil obrigatório");
    Validate.isTrue(nomeCivil.length() <= 70, "Nome civil excede 70 caracteres");
    this.nomeSocial = Objects.requireNonNull(nomeSocial);
    nomeSocial.ifPresent(
        s -> {
          Validate.notBlank(s, "Nome social em branco");
          Validate.isTrue(s.length() <= 70, "Nome social excede 70 caracteres");
        });
    this.nascimento = Objects.requireNonNull(nascimento);
    this.dataCadastro = Objects.requireNonNull(dataCadastro);
    Validate.isTrue(!nascimento.isAfter(dataCadastro), "Nascimento futuro");
    Validate.isTrue(
        !nascimento.plusYears(18).isAfter(dataCadastro), "Idade mínima de 18 anos completos");
    this.endereco = Objects.requireNonNull(endereco);
    this.contatos = List.copyOf(contatos);
    this.qualificacao = Objects.requireNonNull(qualificacao);
    for (var categoria : List.of("EMAIL", "TELEFONE"))
      Validate.isTrue(
          this.contatos.stream()
                  .filter(c -> c.categoria().equals(categoria) && c.principal())
                  .count()
              == 1,
          "Exatamente um contato principal de cada categoria");
    Validate.isTrue(
        !qualificacao.renda().referencia().isAfter(dataCadastro), "Referência de renda futura");
  }

  @Override
  public Optional<ClienteIdentificador> getIdentificador() {
    return identificador;
  }

  public Cpf getCpf() {
    return cpf;
  }

  public String getNomeCivil() {
    return nomeCivil;
  }

  public Optional<String> getNomeSocial() {
    return nomeSocial;
  }

  public LocalDate getNascimento() {
    return nascimento;
  }

  public LocalDate getDataCadastro() {
    return dataCadastro;
  }

  public Endereco getEndereco() {
    return endereco;
  }

  public List<Contato> getContatos() {
    return contatos;
  }

  public QualificacaoCliente getQualificacao() {
    return qualificacao;
  }

  public String nomeExibido() {
    return nomeSocial.orElse(nomeCivil);
  }

  public DadosCadastrais getDadosCadastrais() {
    return new DadosCadastrais(
        cpf, nomeCivil, nomeSocial, nascimento, dataCadastro, endereco, contatos, qualificacao);
  }

  public record DadosCadastrais(
      Cpf cpf,
      String nomeCivil,
      Optional<String> nomeSocial,
      LocalDate nascimento,
      LocalDate dataCadastro,
      Endereco endereco,
      List<Contato> contatos,
      QualificacaoCliente qualificacao)
      implements dev.sauloaraujo.d5.framework.dominio.IObjetoValor {
    public DadosCadastrais {
      contatos = List.copyOf(contatos);
      new Cliente(
          Optional.empty(),
          cpf,
          nomeCivil,
          nomeSocial,
          nascimento,
          dataCadastro,
          endereco,
          contatos,
          qualificacao);
    }

    public Cliente criarCliente() {
      return new Cliente(
          Optional.empty(),
          cpf,
          nomeCivil,
          nomeSocial,
          nascimento,
          dataCadastro,
          endereco,
          contatos,
          qualificacao);
    }
  }
}
