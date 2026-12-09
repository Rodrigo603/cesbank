import { useState } from 'react';
import { useMutation, useSuspenseQuery } from '@tanstack/react-query';
import { clienteConsultas, mensagemErro, useNotificacoes } from '../../../d5';
import { consultaDados, dadosApi } from './dados-cliente.api';

export const loader = () => clienteConsultas.ensureQueryData(consultaDados());

export function DadosCliente() {
  const { data } = useSuspenseQuery(consultaDados());
  const { publicar } = useNotificacoes();
  const [atual, setAtual] = useState('');
  const [nova, setNova] = useState('');
  const [tipo, setTipo] = useState('EMAIL');
  const [valor, setValor] = useState('');
  const [codigo, setCodigo] = useState('');
  const senha = useMutation({ mutationFn: () => dadosApi.senha({ senhaAtual: atual, novaSenha: nova, canal: 'WEB' }), onSuccess: () => publicar('sucesso', 'Senha alterada.'), onError: e => publicar('erro', mensagemErro(e)) });
  const contato = useMutation({ mutationFn: () => dadosApi.contato({ tipo, valor, canal: 'WEB' }), onSuccess: () => publicar('sucesso', 'Codigo enviado para a caixa de notificacoes.'), onError: e => publicar('erro', mensagemErro(e)) });
  const confirmar = useMutation({ mutationFn: () => dadosApi.confirmar(codigo), onSuccess: () => publicar('sucesso', 'Contato confirmado.'), onError: e => publicar('erro', mensagemErro(e)) });
  return <main><h1>Meus dados</h1><p>{data.nomeCivil} — CPF {data.cpf}</p><h2>Alterar senha</h2><form onSubmit={e => { e.preventDefault(); senha.mutate(); }}><input type="password" placeholder="Senha atual" value={atual} minLength={1} required onChange={e => setAtual(e.target.value)} /><input type="password" placeholder="Nova senha" value={nova} minLength={8} required onChange={e => setNova(e.target.value)} /><button type="submit" disabled={senha.isPending}>Alterar senha</button></form><h2>Alterar contato</h2><form onSubmit={e => { e.preventDefault(); contato.mutate(); }}><select aria-label="Tipo de contato" value={tipo} onChange={e => setTipo(e.target.value)}><option value="EMAIL">E-mail</option><option value="TELEFONE">Telefone</option></select><input placeholder="Novo contato" value={valor} required onChange={e => setValor(e.target.value)} /><button type="submit" disabled={contato.isPending}>Enviar codigo</button></form><h2>Confirmar contato</h2><form onSubmit={e => { e.preventDefault(); confirmar.mutate(); }}><input placeholder="Codigo recebido" value={codigo} inputMode="numeric" pattern="[0-9]{6}" minLength={6} maxLength={6} required onChange={e => setCodigo(e.target.value)} /><button type="submit" disabled={confirmar.isPending}>Confirmar</button></form></main>;
}
