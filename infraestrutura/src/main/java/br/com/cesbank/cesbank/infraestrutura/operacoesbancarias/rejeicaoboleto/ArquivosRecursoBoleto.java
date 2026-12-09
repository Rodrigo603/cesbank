package br.com.cesbank.cesbank.infraestrutura.operacoesbancarias.rejeicaoboleto;

import java.util.NoSuchElementException;
import java.util.UUID;

import org.apache.commons.lang3.Validate;
import org.springframework.stereotype.Component;

import br.com.cesbank.cesbank.aplicacao.operacoesbancarias.boleto.spi.IArquivosRecursoBoleto;
import jakarta.persistence.EntityManager;

@Component
public class ArquivosRecursoBoleto implements IArquivosRecursoBoleto {
    private final EntityManager entidades;

    public ArquivosRecursoBoleto(EntityManager entidades) {
        this.entidades = entidades;
    }

    @Override
    public UUID incluir(Arquivo arquivo) {
        Validate.notBlank(arquivo.nome(), "Informe o nome do anexo.");
        Validate.isTrue(arquivo.nome().length() <= 255 && !arquivo.nome().chars().anyMatch(Character::isISOControl),
                "Nome de anexo inválido.");
        Validate.isTrue(arquivo.conteudo().length > 0, "Envie um anexo com conteúdo.");
        Validate.isTrue(arquivo.conteudo().length <= LIMITE_BYTES_POR_ANEXO, "Cada anexo deve ter até 1 MB.");
        var identificador = UUID.randomUUID();
        entidades.persist(new ArquivoRecursoBoletoJpa(identificador, arquivo));
        return identificador;
    }

    @Override
    public Arquivo buscar(UUID identificador) {
        var arquivo = entidades.find(ArquivoRecursoBoletoJpa.class, identificador);
        if (arquivo == null) {
            throw new NoSuchElementException("Anexo não encontrado.");
        }
        return arquivo.paraArquivo();
    }
}
