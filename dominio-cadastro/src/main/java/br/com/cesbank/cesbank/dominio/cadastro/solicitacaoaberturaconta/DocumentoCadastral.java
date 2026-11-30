package br.com.cesbank.cesbank.dominio.cadastro.solicitacaoaberturaconta;

import br.com.cesbank.cesbank.dominio.cadastro.cliente.Cpf;
import dev.sauloaraujo.d5.framework.dominio.IObjetoValor;
import java.time.LocalDate;
import java.util.*;
import org.apache.commons.lang3.Validate;

public record DocumentoCadastral(
    String tipo,
    String numero,
    String cpf,
    LocalDate validade,
    String nomeArquivo,
    String conteudoBase64)
    implements IObjetoValor {
  public DocumentoCadastral {
    tipo = Validate.notBlank(tipo, "Tipo obrigatório");
    numero = Validate.notBlank(numero, "Número obrigatório");
    new Cpf(cpf);
    Objects.requireNonNull(validade);
    nomeArquivo = Validate.notBlank(nomeArquivo, "Nome do arquivo obrigatório");
    conteudoBase64 = Validate.notBlank(conteudoBase64, "Anexo vazio");
    int tamanho = Base64.getDecoder().decode(conteudoBase64).length;
    Validate.isTrue(tamanho > 0 && tamanho <= 5 * 1024 * 1024, "Anexo deve ter até 5 MiB");
  }
}
