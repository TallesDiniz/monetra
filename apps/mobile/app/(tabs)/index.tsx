import { StatusBar } from 'expo-status-bar';
import { SafeAreaView, Text, View } from 'react-native';
import { formatCurrency } from '@financas/shared';
import { useAuth } from '../../contexts/AuthContext';

export default function HomeScreen() {
  const { user } = useAuth();
  const balanceCents = 0;
  const expensesCents = 0;

  return (
    <SafeAreaView className="flex-1 bg-brand-black">
      <StatusBar style="light" />

      <View className="px-6 pt-8 pb-6">
        <Text className="font-poppins-semibold text-white text-xl">
          Olá, {user?.name ?? 'Usuário'}
        </Text>
        <Text className="font-poppins text-neutral-400 text-xs mt-1">
          Resumo financeiro do período
        </Text>

        <View className="flex-row items-center justify-between mt-6">
          <View className="flex-1 pr-4">
            <Text className="font-poppins text-neutral-400 text-xs">
              Saldo total
            </Text>
            <Text className="font-poppins-bold text-white text-2xl mt-1">
              {formatCurrency(balanceCents)}
            </Text>
          </View>

          <View className="w-px h-10 bg-neutral-700" />

          <View className="flex-1 pl-4">
            <Text className="font-poppins text-neutral-400 text-xs">
              Despesas
            </Text>
            <Text className="font-poppins-bold text-white text-2xl mt-1">
              {formatCurrency(-expensesCents)}
            </Text>
          </View>
        </View>

        <View className="mt-5 h-3 w-full rounded-full bg-neutral-800 overflow-hidden">
          <View className="h-full w-1/4 rounded-full bg-white" />
        </View>
      </View>

      <View className="flex-1 bg-brand-surface rounded-t-[32px] px-6 pt-8">
        <View className="bg-brand-card rounded-2xl p-5 border border-brand-border">
          <Text className="font-poppins-semibold text-brand-black text-base">
            Sessão ativa
          </Text>
          <Text className="font-poppins text-brand-muted text-sm mt-2 leading-5">
            Você está autenticado como {user?.email}. Os próximos épicos vão
            conectar contas, categorias, transações, cartões e gráficos nesta
            tela.
          </Text>
        </View>
      </View>
    </SafeAreaView>
  );
}
