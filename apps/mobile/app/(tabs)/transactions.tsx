import { StatusBar } from 'expo-status-bar';
import { SafeAreaView, Text, View } from 'react-native';

export default function TransactionsPlaceholderScreen() {
  return (
    <SafeAreaView className="flex-1 bg-brand-black">
      <StatusBar style="light" />
      <View className="px-6 pt-8 pb-6">
        <Text className="font-poppins-bold text-white text-2xl">Transações</Text>
      </View>
      <View className="flex-1 bg-brand-surface rounded-t-[32px] px-6 pt-8">
        <View className="bg-brand-card rounded-2xl p-5 border border-brand-border">
          <Text className="font-poppins text-brand-muted text-sm">
            Listagem e lançamento de receitas e despesas serão adicionados no Épico E3.
          </Text>
        </View>
      </View>
    </SafeAreaView>
  );
}
