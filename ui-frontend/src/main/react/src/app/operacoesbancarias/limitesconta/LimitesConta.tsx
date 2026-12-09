import { useState } from 'react';
import { useMutation, useSuspenseQuery } from '@tanstack/react-query';
import { useParams } from 'react-router';
import { clienteConsultas, mensagemErro, useNotificacoes } from '../../../d5';
import estilos from '../transferencia/transferencia.module.css';
import { atualizarLimites, consultaHistorico, consultaLimites, limitesApi, type ValoresLimites } from './limites-conta.api';

const dinheiro = (valor: string) => ({ valor, moeda: 'BRL' });
export const loader = ({ params }: { params: { conta?: string } }) => {
  const conta = params.conta ?? '';
  return Promise.all([
    clienteConsultas.ensureQueryData(consultaLimites(conta)),
    clienteConsultas.ensureQueryData(consultaHistorico(conta)),
  ]);
};

export function LimitesConta() {
  const { conta = '' } = useParams<{ conta?: string }>();
  const { data } = useSuspenseQuery(consultaLimites(conta));
  const { data: historico } = useSuspenseQuery(consultaHistorico(conta));
  const { publicar } = useNotificacoes();
  const [valores, setValores] = useState<ValoresLimites>(data.valoresVigentes);
  const [codigo, setCodigo] = useState('');
  const solicitar = useMutation({
    mutationFn: () => limitesApi.solicitar(conta, valores),
    onSuccess: () => publicar('sucesso', 'Solicitação registrada. Enviamos um código de 6 dígitos para seus avisos (Contestações). Ele vale por 5 minutos.'),
    onError: (e) => publicar('erro', mensagemErro(e)),
  });
  const confirmar = useMutation({
    mutationFn: () => limitesApi.confirmar(data.identificador, codigo),
    onSuccess: async () => { await atualizarLimites(conta); setCodigo(''); publicar('sucesso', 'Limites confirmados.'); },
    onError: (e) => publicar('erro', mensagemErro(e)),
  });
  const campo = (nome: keyof ValoresLimites, rotulo: string) => (
    <label key={nome}>{rotulo}
      <input value={valores[nome].valor} inputMode="decimal" type="number" min="0" step="0.01" required onChange={(e) =>
        setValores({ ...valores, [nome]: dinheiro(e.target.value) })} />
    </label>
  );
  return <main className={estilos['tela']}>
    <h1>Limites da conta</h1>
    <p>Conta {data.conta}. Toda alteração exige confirmação adicional.</p>
    <form onSubmit={(e) => { e.preventDefault(); solicitar.mutate(); }}>
      {campo('diario', 'Limite diário')}
      {campo('porTransacao', 'Limite por transação')}
      {campo('noturno', 'Limite noturno (20h às 6h)')}
      {campo('saque', 'Limite de saque')}
      <button type="submit" disabled={solicitar.isPending}>Solicitar alteração</button>
    </form>
    <form onSubmit={(e) => { e.preventDefault(); confirmar.mutate(); }}>
      <label>Código do segundo fator<input value={codigo} inputMode="numeric" pattern="[0-9]{6}" minLength={6} maxLength={6} required onChange={(e) => setCodigo(e.target.value)} /></label>
      <button type="submit" disabled={confirmar.isPending || !codigo}>Confirmar alteração</button>
    </form>
    <h2>Histórico</h2>
    <ul>{historico.map((a, i) => <li key={`${a.limite}-${i}`}>{a.limite}: {a.valorAnterior.valor} → {a.valorSolicitado.valor} ({a.situacao})</li>)}</ul>
  </main>;
}
