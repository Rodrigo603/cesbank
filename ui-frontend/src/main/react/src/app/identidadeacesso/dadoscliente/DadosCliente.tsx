import { useState } from 'react';
import { useMutation, useSuspenseQuery } from '@tanstack/react-query';
import { useParams } from 'react-router';
import { clienteConsultas, mensagemErro, useNotificacoes } from '../../../d5';
import { consultaDados, dadosApi } from './dados-cliente.api';

export const loader = ({ params }: { params: { cliente?: string } }) => clienteConsultas.ensureQueryData(consultaDados(params.cliente ?? ''));
export function DadosCliente() {
  const { cliente = '' } = useParams(); const { data } = useSuspenseQuery(consultaDados(cliente)); const { publicar } = useNotificacoes();
  const [atual, setAtual] = useState(''); const [nova, setNova] = useState(''); const [codigo, setCodigo] = useState('');
  const senha = useMutation({ mutationFn: () => dadosApi.senha(cliente, { senhaAtual: atual, novaSenha: nova, canal: 'WEB' }), onSuccess: () => publicar('sucesso', 'Senha alterada.'), onError: e => publicar('erro', mensagemErro(e)) });
  const confirmar = useMutation({ mutationFn: () => dadosApi.confirmar(cliente, codigo), onSuccess: () => publicar('sucesso', 'Contato confirmado.'), onError: e => publicar('erro', mensagemErro(e)) });
  return <main><h1>Meus dados</h1><p>{data.nomeCivil} — CPF {data.cpf}</p><h2>Alterar senha</h2><form onSubmit={e => { e.preventDefault(); senha.mutate(); }}><input type="password" placeholder="Senha atual" value={atual} onChange={e => setAtual(e.target.value)} /><input type="password" placeholder="Nova senha" value={nova} onChange={e => setNova(e.target.value)} /><button>Alterar senha</button></form><h2>Confirmar contato</h2><form onSubmit={e => { e.preventDefault(); confirmar.mutate(); }}><input placeholder="Código recebido" value={codigo} onChange={e => setCodigo(e.target.value)} /><button>Confirmar</button></form></main>;
}
