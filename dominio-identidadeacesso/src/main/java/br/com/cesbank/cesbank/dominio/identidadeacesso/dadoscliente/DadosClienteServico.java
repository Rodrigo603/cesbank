package br.com.cesbank.cesbank.dominio.identidadeacesso.dadoscliente;

import br.com.cesbank.cesbank.dominio.Autorizacao;
import br.com.cesbank.cesbank.dominio.identidadeacesso.dadoscliente.spi.DadosClienteRepositorioProxy;
import br.com.cesbank.cesbank.dominio.identidadeacesso.dadoscliente.spi.IDadosClienteRepositorio;
import dev.sauloaraujo.d5.framework.dominio.impl.AgregadoServicoAbstrato;
import dev.sauloaraujo.d5.framework.dominio.spi.ISegurancaServico;
import java.time.Instant;
import java.util.*;
import org.apache.commons.lang3.Validate;

public final class DadosClienteServico extends AgregadoServicoAbstrato<DadosClienteIdentificador, DadosCliente, DadosClienteAutorizacoes> {
  public static final String IDENTIFICADOR_INEXISTENTE_MODELO = "Dados do cliente inexistentes: %s";
  private final DadosClienteRepositorioProxy repositorio;
  public DadosClienteServico(ISegurancaServico seguranca, IDadosClienteRepositorio repositorio) {
    super(seguranca, repositorio, "Dados do cliente existentes: %s", IDENTIFICADOR_INEXISTENTE_MODELO);
    this.repositorio = new DadosClienteRepositorioProxy(Objects.requireNonNull(repositorio));
  }
  @Override public DadosClienteAutorizacoes criarAutorizacoes(Optional<DadosClienteIdentificador> id) {
    Objects.requireNonNull(id);
    return new DadosClienteAutorizacoes(getSegurancaServico().possuiAutorizacao(Autorizacao.USUARIO.name())
        || getSegurancaServico().possuiAutorizacao(Autorizacao.ADMINISTRADOR.name()));
  }
  public DadosCliente consultar(String cliente) { return repositorio.buscarPorCliente(Objects.requireNonNull(cliente)); }
  public String clienteAutenticado() {
    return Validate.notBlank(getSegurancaServico().getUsuario(), "Cliente autenticado obrigatório");
  }
  public DadosCliente alterarSenha(String cliente, String atual, String nova, String canal) {
    var d = consultar(cliente); d.alterarSenha(atual, nova, canal, Instant.now()); repositorio.alterar(d); return d;
  }
  public DadosCliente solicitarContato(String cliente, String tipo, String valor, String canal) {
    var d = consultar(cliente); d.solicitarContato(tipo, valor, canal, Instant.now()); repositorio.alterar(d); return d;
  }
  public DadosCliente confirmarContato(String cliente, String codigo) {
    var d = consultar(cliente); d.confirmarContato(codigo, Instant.now()); repositorio.alterar(d); return d;
  }
  public void solicitarCorrecao(String cliente, String documentos) {
    var d = consultar(cliente); d.solicitarCorrecao(documentos, Instant.now()); repositorio.alterar(d);
  }
}
