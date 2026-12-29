import { Text, View } from 'react-native';
import { Ionicons } from '@expo/vector-icons';
import { CREDIT_CARD_BANKS } from '@financas/shared';

interface BankBadgeProps {
  bankCode?: string | null;
  size?: 'sm' | 'md';
  inverted?: boolean;
}

/**
 * Minimalist monochrome bank monogram badge aligned with Monetra's black/white/gray design.
 */
export function BankBadge({
  bankCode,
  size = 'md',
  inverted = false,
}: BankBadgeProps) {
  const normalized = (bankCode ?? 'OTHER').toUpperCase();
  const option = CREDIT_CARD_BANKS.find((b) => b.code === normalized);
  const shortLabel = option?.shortLabel ?? '';

  const boxSize = size === 'sm' ? 22 : 38;
  const radius = size === 'sm' ? 7 : 12;
  const fontSize = size === 'sm' ? 9 : shortLabel.length >= 3 ? 11 : 13;
  const bgColor = inverted ? '#FFFFFF' : '#171717';
  const fgColor = inverted ? '#0A0A0A' : '#FFFFFF';
  const borderColor = inverted ? '#E5E5E5' : '#404040';

  return (
    <View
      style={{
        width: boxSize,
        height: boxSize,
        borderRadius: radius,
        backgroundColor: bgColor,
        borderColor,
        borderWidth: 1,
        alignItems: 'center',
        justifyContent: 'center',
      }}
    >
      {shortLabel ? (
        <Text
          style={{
            color: fgColor,
            fontSize,
            fontFamily: 'Poppins_700Bold',
            includeFontPadding: false,
          }}
        >
          {shortLabel}
        </Text>
      ) : (
        <Ionicons
          name="card-outline"
          size={size === 'sm' ? 12 : 18}
          color={fgColor}
        />
      )}
    </View>
  );
}
