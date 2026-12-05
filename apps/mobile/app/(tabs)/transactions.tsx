import { Link } from 'expo-router';
import { StatusBar } from 'expo-status-bar';
import { Pressable, SafeAreaView, Text, View } from 'react-native';

export default function TransactionsPlaceholderScreen() {
  return (
    <SafeAreaView className="flex-1 bg-brand-black">
      <StatusBar style="light" />
      <View className="flex-1 bg-brand-black">
        <View className="px-6 pt-8 pb-6 flex-row items-center justify-between">
          <Text className="font-poppins-bold text-white text-2xl">
            Transações
          </Text>
          <Link href="/modals/new-transaction" asChild>
            <Pressable className="bg-white rounded-full px-4 py-2">
              <Text className="font-poppins-semibold text-brand-black text-xs">
                + Nova
              </Text>
            </Pressable>
          </Link>
        </View>
        <View className="flex-1 bg-brand-surface rounded-t-[32px] px-6 pt-8">
          <View className="bg-brand-card rounded-2xl p-5 border border-brand-border">
            <Text className="font-poppins text-brand-muted text-sm">
              Use o botão "+ Nova" para registrar receitas e despesas. A listagem
              completa com filtros entra na issue #13.
            </Text>
          </View>
        </View>
      </View>
    </SafeAreaView>
  );
}
