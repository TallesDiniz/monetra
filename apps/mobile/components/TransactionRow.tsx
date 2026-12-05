import { Pressable, Text, View } from 'react-native';
import { Ionicons } from '@expo/vector-icons';
import {
  formatCurrency,
  formatShortPtBrDate,
  type TransactionResponse,
} from '@financas/shared';

export interface TransactionRowProps {
  transaction: TransactionResponse;
  onPress: (transaction: TransactionResponse) => void;
}

export function TransactionRow({ transaction, onPress }: TransactionRowProps) {
  const isExpense = transaction.type === 'EXPENSE';
  const signedAmountCents = isExpense
    ? -transaction.amountCents
    : transaction.amountCents;

  return (
    <Pressable
      onPress={() => onPress(transaction)}
      className="flex-row items-center bg-brand-card rounded-2xl px-4 py-3.5 border border-brand-border active:opacity-80"
    >
      <View className="w-11 h-11 rounded-xl bg-brand-surface border border-brand-border items-center justify-center mr-3.5">
        <Ionicons
          name={isExpense ? 'arrow-down-outline' : 'arrow-up-outline'}
          size={18}
          color="#0A0A0A"
        />
      </View>

      <View className="flex-1 pr-3">
        <Text
          numberOfLines={1}
          className="font-poppins-semibold text-brand-black text-sm"
        >
          {transaction.description}
        </Text>
        <Text
          numberOfLines={1}
          className="font-poppins text-brand-muted text-xs mt-0.5"
        >
          {formatShortPtBrDate(transaction.date)} · {transaction.categoryName} ·{' '}
          {transaction.accountName}
        </Text>
      </View>

      <Text className="font-poppins-semibold text-brand-black text-sm">
        {formatCurrency(signedAmountCents)}
      </Text>
    </Pressable>
  );
}
