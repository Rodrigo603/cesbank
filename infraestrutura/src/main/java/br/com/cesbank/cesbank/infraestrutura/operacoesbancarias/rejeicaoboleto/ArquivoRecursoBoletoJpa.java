package br.com.cesbank.cesbank.infraestrutura.operacoesbancarias.rejeicaoboleto;

import static br.com.cesbank.cesbank.aplicacao.operacoesbancarias.boleto.spi.IArquivosRecursoBoleto.LIMITE_BYTES_POR_ANEXO;

import java.util.UUID;

import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

import br.com.cesbank.cesbank.aplicacao.operacoesbancarias.boleto.spi.IArquivosRecursoBoleto.Arquivo;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

@Entity
@Table(name = "ARB_ARQUIVO_RECURSO")
class ArquivoRecursoBoletoJpa {
    @Id
    @Column(name = "ARB_UUID")
    private UUID identificador;

    @NotNull
    @Size(max = 255)
    @Column(name = "ARB_NOME")
    private String nome;

    @NotNull
    @JdbcTypeCode(SqlTypes.VARBINARY)
    @Column(name = "ARB_CONTEUDO", length = LIMITE_BYTES_POR_ANEXO)
    private byte[] conteudo;

    @SuppressWarnings("NullAway.Init")
    protected ArquivoRecursoBoletoJpa() {}

    ArquivoRecursoBoletoJpa(UUID identificador, Arquivo arquivo) {
        this.identificador = identificador;
        this.nome = arquivo.nome();
        this.conteudo = arquivo.conteudo().clone();
    }

    Arquivo paraArquivo() {
        return new Arquivo(nome, conteudo.clone());
    }
}
