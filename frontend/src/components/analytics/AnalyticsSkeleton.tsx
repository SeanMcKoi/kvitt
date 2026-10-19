export default function AnalyticsSkeleton() {
    return (
        <div
            role="status"
            aria-label="Loading analytics"
            className="animate-pulse"
        >
            <div className="grid max-w-5xl grid-cols-2 gap-3 sm:gap-4 lg:grid-cols-4">
                {[0, 1, 2, 3].map((index) => (
                    <div
                        key={index}
                        className="rounded-2xl border border-gray-200 p-4 sm:p-6"
                    >
                        <div className="h-4 w-24 rounded bg-gray-200" />
                        <div className="mt-3 h-7 w-32 rounded bg-gray-200" />
                        <div className="mt-3 h-3 w-28 rounded bg-gray-100" />
                    </div>
                ))}
            </div>

            <div className="mt-8 h-80 max-w-5xl rounded-2xl bg-gray-100" />

            <div className="mt-8 grid max-w-5xl gap-4 lg:grid-cols-2">
                <div className="h-64 rounded-2xl bg-gray-100" />
                <div className="h-64 rounded-2xl bg-gray-100" />
            </div>
        </div>
    );
}
