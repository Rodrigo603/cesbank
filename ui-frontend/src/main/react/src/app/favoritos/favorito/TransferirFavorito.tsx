import { useMutation, useSuspenseQuery } from '@tanstack/react-query';
import { useState } from 'react';
import { useForm } from 'react-hook-form';
import { Link, useNavigate, useParams } from 'react-router';
import { clienteConsultas, ErroHttp, mensagemErro, useNotificacoes } from '../../../d5';
import {
  consultaInclusao as consultaContas,
  baseTransferencia,
  formatarValor,
  normalizarValor,
} from '../../operacoesbancarias/transferencia/transferencia.api';
import { atualizarFavoritos, baseFavorito, consultaAlteracao } from './favorito.api';
import type { PreviaFavorito, ResultadoFavorito } from './transferencia-favorito.api';
import { transferenciaFavoritoApi } from './transferencia-favorito.api';
import estilos from './favorito.module.css';

export const loader = async ({ params }: { params: Record<string, string | undefined> }) => {
  await Promise.all([
    clienteConsultas.ensureQueryData(consultaAlteracao(params['identificador']!)),
    clienteConsultas.ensureQueryData(consultaContas),
  ]);
  return null;
};

interface Dados {
  contaOrigem: string;
  valor: string;
}

interface Confirmacao {
  dados: Dados;
  previa: PreviaFavorito;
  idRequisicao: string;
}

export function TransferirFavorito() {
  const id = useParams()['identificador']!;
  const { data } = useSuspenseQuery(consultaAlteracao(id));
  const { data: referencias } = useSuspenseQuery(consultaContas);
  const [confirmacao, confirmar] = useState<Confirmacao>();
  const [invalido, marcarInvalido] = useState(false);
  const {
    register,
    handleSubmit,
    formState: { errors },
  } = useForm<Dados>();
  const { publicar } = useNotificacoes();
  const navegar = useNavigate();
  const atualizar = async () => {
    await Promise.all([
      atualizarFavoritos(),
      clienteConsultas.invalidateQueries({ queryKey: ['F002'] }),
    ]);
  };
  const concluir = async (r: ResultadoFavorito) => {
    await atualizar();
    if (r.invalido) {
      marcarInvalido(true);
      confirmar(undefined);
    }
    publicar(r.situacao === 'EFETIVADA' ? 'sucesso' : 'erro', r.mensagem);
    if (r.identificador)
      await navegar(
        baseTransferencia + '/' + encodeURIComponent(r.identificador) + '/visualizacao',
      );
  };
  const previa = useMutation({
    mutationFn: async (dados: Dados) => ({
      dados: { ...dados, valor: normalizarValor(dados.valor)! },
      previa: await transferenciaFavoritoApi.previsualizar(id, dados.contaOrigem),
      idRequisicao: crypto.randomUUID(),
    }),
    onSuccess: async (r) => {
      if (r.previa.invalido) {
        marcarInvalido(true);
        await atualizarFavoritos();
        publicar('erro', 'Destino inexistente. Revalide o favorito antes de usar.');
      } else confirmar(r);
    },
    onError: (e) => publicar('erro', mensagemErro(e)),
  });
  const transferencia = useMutation({
    mutationFn: (c: Confirmacao) =>
      transferenciaFavoritoApi.confirmar(id, {
        idRequisicao: c.idRequisicao,
        contaOrigem: c.dados.contaOrigem,
        valor: { valor: c.dados.valor, moeda: 'BRL' },
        destinoConfirmado: c.previa.destino,
        confirmado: true,
      }),
    onSuccess: concluir,
    onError: async (e) => {
      const corpo = e instanceof ErroHttp ? (e.corpo as ResultadoFavorito | null) : null;
      if (
        e instanceof ErroHttp &&
        e.status === 422 &&
        corpo &&
        (corpo.invalido || corpo.identificador)
      )
        await concluir(corpo);
      else publicar('erro', mensagemErro(e));
    },
  });
  const contas = referencias.contas.projecoes.filter((c) => c.ativa && c.moeda === 'BRL');
  const ocupado = previa.isPending || transferencia.isPending;
  return (
    <main className={estilos['tela']}>
      <h1>Transferir para {data.agregado.apelido}</h1>
      <Link to={baseFavorito + '/pesquisa'}>Voltar aos favoritos</Link>
      {data.agregado.invalido || invalido ? (
        <p role="alert">Favorito inválido. Revalide o destino na lista de favoritos.</p>
      ) : confirmacao ? (
        <section className={estilos['cartao']}>
          <h2>Confira o destinatário</h2>
          <p>{confirmacao.previa.recebedor?.nomeRecebedor}</p>
          <p>{confirmacao.previa.recebedor?.documentoRecebedor}</p>
          <p>{formatarValor(confirmacao.dados.valor)}</p>
          <button disabled={ocupado} onClick={() => transferencia.mutate(confirmacao)}>
            Confirmar transferência
          </button>
          <button disabled={ocupado} onClick={() => confirmar(undefined)}>
            Voltar
          </button>
        </section>
      ) : (
        <form
          className={estilos['cartao']}
          noValidate
          onSubmit={handleSubmit((d) => previa.mutate(d))}
        >
          <fieldset className={estilos['campos']} disabled={ocupado || contas.length === 0}>
            <label>
              Conta de origem
              <select {...register('contaOrigem', { required: true })}>
                <option value="">Selecione</option>
                {contas.map((c) => (
                  <option key={c.identificador} value={c.identificador}>
                    Agência {c.agencia} · Conta {c.numero}
                  </option>
                ))}
              </select>
            </label>
            <label>
              Valor
              <input
                inputMode="decimal"
                {...register('valor', {
                  validate: (v) => {
                    const valor = normalizarValor(v);
                    return valor !== null && !/^0\.00$/.test(valor);
                  },
                })}
              />
            </label>
            {Object.keys(errors).length > 0 && (
              <p role="alert">Selecione a conta e informe um valor positivo.</p>
            )}
            <button type="submit">Conferir destinatário</button>
          </fieldset>
          {contas.length === 0 && <p>Nenhuma conta própria ativa em reais está disponível.</p>}
        </form>
      )}
    </main>
  );
}
