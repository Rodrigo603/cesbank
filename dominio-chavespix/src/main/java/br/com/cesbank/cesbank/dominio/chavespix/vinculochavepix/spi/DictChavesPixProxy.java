package br.com.cesbank.cesbank.dominio.chavespix.vinculochavepix.spi;

import br.com.cesbank.cesbank.dominio.chavespix.vinculochavepix.*;
import java.util.Objects;
import org.apache.commons.lang3.Validate;

/** Protege o acesso ao DICT e mantém o contrato do adaptador externo. */
public final class DictChavesPixProxy implements IDictChavesPix {
  private final IDictChavesPix alvo;

  public DictChavesPixProxy(IDictChavesPix alvo) {
    this.alvo = Objects.requireNonNull(alvo);
  }

  @Override
  public boolean disponivel(ChavePix chave) {
    return alvo.disponivel(Objects.requireNonNull(chave));
  }

  @Override
  public void cadastrar(String requestId, ChavePix chave, TitularContaChavePix titular) {
    alvo.cadastrar(
        Validate.notBlank(requestId), Objects.requireNonNull(chave), Objects.requireNonNull(titular));
  }

  @Override
  public void excluir(String requestId, ChavePix chave) {
    alvo.excluir(Validate.notBlank(requestId), Objects.requireNonNull(chave));
  }

  @Override
  public DadosChaveDict consultar(ChavePix chave) {
    return alvo.consultar(Objects.requireNonNull(chave));
  }
}
