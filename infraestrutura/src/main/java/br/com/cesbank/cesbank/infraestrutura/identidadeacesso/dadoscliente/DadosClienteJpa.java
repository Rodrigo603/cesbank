package br.com.cesbank.cesbank.infraestrutura.identidadeacesso.dadoscliente;

import br.com.cesbank.cesbank.dominio.identidadeacesso.dadoscliente.*;
import dev.sauloaraujo.d5.framework.infraestrutura.IAgregadoJpa;
import jakarta.persistence.*;
import jakarta.validation.constraints.NotNull;
import java.time.*;
import java.util.*;
import org.jspecify.annotations.Nullable;

@Entity @Table(name = "DCL_DADOS_CLIENTE")
public class DadosClienteJpa implements IAgregadoJpa<DadosCliente> {
  @Id @GeneratedValue(strategy = GenerationType.IDENTITY) @Column(name = "DCL_ID") private @Nullable Long id;
  @Version @Column(name = "DCL_VERSAO") private @Nullable Long versao;
  @NotNull @Column(name = "DCL_CLIENTE", nullable = false) private String cliente;
  @NotNull @Column(name = "DCL_CPF", nullable = false) private String cpf;
  @NotNull @Column(name = "DCL_NASCIMENTO", nullable = false) private LocalDate nascimento;
  @NotNull @Column(name = "DCL_NOME_CIVIL", nullable = false) private String nomeCivil;
  @Column(name = "DCL_NOME_SOCIAL") private @Nullable String nomeSocial;
  @NotNull @Column(name = "DCL_EMAIL", nullable = false) private String email;
  @NotNull @Column(name = "DCL_TELEFONE", nullable = false) private String telefone;
  @NotNull @Column(name = "DCL_SENHA_RESUMO", nullable = false) private String senhaResumo;
  @NotNull @Column(name = "DCL_SENHA_SAL", nullable = false) private String senhaSal;
  @Column(name = "DCL_PENDENTE_TIPO") private @Nullable String pendenteTipo;
  @Column(name = "DCL_PENDENTE_VALOR") private @Nullable String pendenteValor;
  @Column(name = "DCL_PENDENTE_CODIGO") private @Nullable String pendenteCodigo;
  @Column(name = "DCL_PENDENTE_EXPIRA_EM") private @Nullable Instant pendenteExpiraEm;
  @ElementCollection(fetch = FetchType.EAGER) @org.hibernate.annotations.Fetch(org.hibernate.annotations.FetchMode.SUBSELECT)
  @CollectionTable(name = "DSH_HISTORICO_SENHA", joinColumns = @JoinColumn(name = "DCL_ID"))
  private List<SenhaJpa> historico = new ArrayList<>();
  @ElementCollection(fetch = FetchType.EAGER) @org.hibernate.annotations.Fetch(org.hibernate.annotations.FetchMode.SUBSELECT)
  @CollectionTable(name = "DSA_AUDITORIA_DADOS", joinColumns = @JoinColumn(name = "DCL_ID"))
  private List<AuditoriaJpa> auditoria = new ArrayList<>();
  @SuppressWarnings("NullAway.Init") protected DadosClienteJpa() {}
  static DadosClienteJpa de(DadosCliente d) {
    var j = new DadosClienteJpa(); j.id=d.getIdentificador().map(i->Long.valueOf(i.toString())).orElse(null);
    j.cliente=d.getCliente(); j.cpf=d.getCpf(); j.nascimento=d.getNascimento(); j.nomeCivil=d.getNomeCivil(); j.nomeSocial=d.getNomeSocial().orElse(null);
    j.email=d.getContato().email(); j.telefone=d.getContato().telefone(); j.senhaResumo=d.getCredencial().resumoAtual().resumo(); j.senhaSal=d.getCredencial().resumoAtual().sal();
    d.getCredencial().pendente().ifPresent(p -> { j.pendenteTipo=p.tipo(); j.pendenteValor=p.valor(); j.pendenteCodigo=p.codigoResumo(); j.pendenteExpiraEm=p.expiraEm(); });
    j.historico=d.getCredencial().historico().stream().map(SenhaJpa::de).toList(); j.auditoria=d.getAuditoria().stream().map(AuditoriaJpa::de).toList(); return j;
  }
  DadosCliente paraDominio() {
    var pendente = pendenteTipo == null
        ? Optional.<ContatoPendente>empty()
        : Optional.of(new ContatoPendente(pendenteTipo, Objects.requireNonNull(pendenteValor),
            Objects.requireNonNull(pendenteCodigo), Objects.requireNonNull(pendenteExpiraEm)));
    return new DadosCliente(Optional.ofNullable(id).map(i -> new DadosClienteIdentificador(i.toString())),
        cliente, cpf, nascimento, nomeCivil, Optional.ofNullable(nomeSocial),
        new Contato(email, telefone), new Credencial(new ResumoSenha(senhaResumo, senhaSal),
            historico.stream().map(SenhaJpa::paraDominio).toList(), pendente),
        auditoria.stream().map(AuditoriaJpa::paraDominio).toList());
  }
  public @Nullable Long getIdentificador(){return id;} public @Nullable Long getVersao(){return versao;} public void definirVersao(@Nullable Long v){versao=v;}
  @Embeddable public static class SenhaJpa {
    @Nullable String resumo;
    @Nullable String sal;
    static SenhaJpa de(ResumoSenha r){var s=new SenhaJpa();s.resumo=r.resumo();s.sal=r.sal();return s;}
    ResumoSenha paraDominio(){return new ResumoSenha(Objects.requireNonNull(resumo), Objects.requireNonNull(sal));}
  }
  @Embeddable public static class AuditoriaJpa {
    @Nullable String tipo;
    @Nullable String canal;
    @Nullable String detalhe;
    @Nullable Instant instante;
    static AuditoriaJpa de(RegistroAuditoria r){var a=new AuditoriaJpa();a.tipo=r.tipo();a.canal=r.canal();a.detalhe=r.detalhe();a.instante=r.instante();return a;}
    RegistroAuditoria paraDominio(){return new RegistroAuditoria(Objects.requireNonNull(tipo), Objects.requireNonNull(canal), Objects.requireNonNull(detalhe), Objects.requireNonNull(instante));}
  }
}
