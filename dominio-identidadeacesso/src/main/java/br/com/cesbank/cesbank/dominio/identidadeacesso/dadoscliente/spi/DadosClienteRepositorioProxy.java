package br.com.cesbank.cesbank.dominio.identidadeacesso.dadoscliente.spi;

import br.com.cesbank.cesbank.dominio.identidadeacesso.dadoscliente.*;
import java.util.Objects;
import org.apache.commons.lang3.Validate;

/** Protege o acesso ao repositório cadastral e delega as operações persistentes. */
public final class DadosClienteRepositorioProxy implements IDadosClienteRepositorio {
  private final IDadosClienteRepositorio alvo;

  public DadosClienteRepositorioProxy(IDadosClienteRepositorio alvo) {
    this.alvo = Objects.requireNonNull(alvo);
  }

  @Override
  public DadosCliente incluir(DadosCliente agregado) {
    return alvo.incluir(Objects.requireNonNull(agregado));
  }

  @Override
  public boolean existePorIdentificador(DadosClienteIdentificador identificador) {
    return alvo.existePorIdentificador(Objects.requireNonNull(identificador));
  }

  @Override
  public DadosCliente buscarPorIdentificador(DadosClienteIdentificador identificador) {
    return alvo.buscarPorIdentificador(Objects.requireNonNull(identificador));
  }

  @Override
  public DadosCliente buscarPorCliente(String cliente) {
    return alvo.buscarPorCliente(Validate.notBlank(cliente));
  }

  @Override
  public void alterar(DadosCliente agregado) {
    alvo.alterar(Objects.requireNonNull(agregado));
  }

  @Override
  public void excluir(DadosClienteIdentificador identificador) {
    alvo.excluir(Objects.requireNonNull(identificador));
  }
}
