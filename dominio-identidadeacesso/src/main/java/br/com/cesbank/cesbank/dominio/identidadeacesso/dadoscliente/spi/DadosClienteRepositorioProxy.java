package br.com.cesbank.cesbank.dominio.identidadeacesso.dadoscliente.spi;

import br.com.cesbank.cesbank.dominio.identidadeacesso.dadoscliente.*;
import java.util.Objects;
import org.apache.commons.lang3.Validate;

/** Protege o acesso ao repositório cadastral e delega as operações persistentes. */
public final class DadosClienteRepositorioProxy {
  private final IDadosClienteRepositorio alvo;

  public DadosClienteRepositorioProxy(IDadosClienteRepositorio alvo) {
    this.alvo = Objects.requireNonNull(alvo);
  }

  public DadosCliente incluir(DadosCliente agregado) {
    return alvo.incluir(Objects.requireNonNull(agregado));
  }

  public boolean existePorIdentificador(DadosClienteIdentificador identificador) {
    return alvo.existePorIdentificador(Objects.requireNonNull(identificador));
  }

  public DadosCliente buscarPorIdentificador(DadosClienteIdentificador identificador) {
    return alvo.buscarPorIdentificador(Objects.requireNonNull(identificador));
  }

  public DadosCliente buscarPorCliente(String cliente) {
    return alvo.buscarPorCliente(Validate.notBlank(cliente));
  }

  public void alterar(DadosCliente agregado) {
    alvo.alterar(Objects.requireNonNull(agregado));
  }

  public void excluir(DadosClienteIdentificador identificador) {
    alvo.excluir(Objects.requireNonNull(identificador));
  }
}
