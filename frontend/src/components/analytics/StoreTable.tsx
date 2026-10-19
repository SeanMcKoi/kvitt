import type { StoreSpent } from "../../services/analyticsService";
import { formatAmount } from "../../utils/format";

interface StoreTableProps {
    stores: StoreSpent[];
}

export default function StoreTable({
    stores,
}: StoreTableProps) {
    return (
        <div className="rounded-2xl border border-gray-200 p-6">
            <h2 className="text-lg font-semibold text-gray-900">
                Top stores
            </h2>

            {stores.length === 0 ? (
                <p className="mt-4 text-sm text-gray-500">
                    No store data yet.
                </p>
            ) : (
                <table className="mt-4 w-full text-sm">
                    <thead>
                        <tr className="border-b border-gray-200 text-left text-gray-500">
                            <th className="pb-2 font-medium">
                                Store
                            </th>

                            <th className="pb-2 text-right font-medium">
                                Receipts
                            </th>

                            <th className="pb-2 text-right font-medium">
                                Spent
                            </th>
                        </tr>
                    </thead>

                    <tbody>
                        {stores.slice(0, 10).map((store) => (
                            <tr
                                key={store.storeName ?? ""}
                                className="border-b border-gray-100 last:border-0"
                            >
                                <td className="py-2.5 font-medium text-gray-700">
                                    {store.storeName || "Unknown store"}
                                </td>

                                <td className="py-2.5 text-right text-gray-500">
                                    {store.receiptCount}
                                </td>

                                <td className="py-2.5 text-right text-gray-900">
                                    {formatAmount(store.totalSpent)} kr
                                </td>
                            </tr>
                        ))}
                    </tbody>
                </table>
            )}
        </div>
    );
}
