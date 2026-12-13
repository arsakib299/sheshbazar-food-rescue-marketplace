<t:page title="help.title">
    <c:set var="ctx" value="${pageContext.request.contextPath}"/>
    <div class="row justify-content-center py-3 py-md-4">
        <article class="col-12 col-lg-9">
            <c:choose>
                <c:when test="${lang == 'bn'}">
                    <h1 class="h2">সাহায্য ও প্রশ্নোত্তর</h1>
                    <p class="text-muted">শেষবাজার কীভাবে কাজ করে, সংক্ষেপে।</p>

                    <h2 class="h5 mt-4">ক্রেতাদের জন্য</h2>
                    <details class="sb-card sb-card-body mb-2"><summary class="fw-semibold">শেষবাজার কী?</summary>
                        <p class="mt-2 mb-0">কাছের দোকানগুলো মেয়াদ ঘনিয়ে আসা কিন্তু নিরাপদ পণ্য কম দামে বিক্রি করে। আপনি অনলাইনে রিজার্ভ করে দোকান থেকে তুলে নেন। টাকা বাঁচে, পণ্যও নষ্ট হয় না।</p></details>
                    <details class="sb-card sb-card-body mb-2"><summary class="fw-semibold">অর্ডার কীভাবে দেব?</summary>
                        <p class="mt-2 mb-0">ডিল কার্টে নিন, চেকআউট করুন। পণ্য আপনার জন্য ${holdMinutes} মিনিট রাখা হয়; এর মধ্যে "ক্যাশ অন পিকআপ" দিয়ে নিশ্চিত করুন। নিশ্চিত হলে ৬ অঙ্কের পিকআপ কোড পাবেন (অ্যাপে আর ইমেইলে)।</p></details>
                    <details class="sb-card sb-card-body mb-2"><summary class="fw-semibold">টাকা কীভাবে দেব?</summary>
                        <p class="mt-2 mb-0">পণ্য নেওয়ার সময় দোকানে নগদ দেবেন। অনলাইন পেমেন্ট এখনো চালু হয়নি।</p></details>
                    <details class="sb-card sb-card-body mb-2"><summary class="fw-semibold">পণ্য কীভাবে তুলব?</summary>
                        <p class="mt-2 mb-0">পিকআপের সময়ের মধ্যে দোকানে গিয়ে আপনার ৬ অঙ্কের কোড দেখান। দোকানদার কোড মিলিয়ে পণ্য দেবেন।</p></details>
                    <details class="sb-card sb-card-body mb-2"><summary class="fw-semibold">অর্ডার বাতিল করা যায়?</summary>
                        <p class="mt-2 mb-0">হ্যাঁ, পিকআপের সময় শুরু হওয়ার আগ পর্যন্ত অর্ডার পেজ থেকে বিনা খরচে বাতিল করতে পারবেন।</p></details>
                    <details class="sb-card sb-card-body mb-2"><summary class="fw-semibold">পণ্য নিতে না গেলে কী হয়?</summary>
                        <p class="mt-2 mb-0">দোকানের পণ্য নষ্ট হয়, তাই না আসাটা "নো-শো" হিসেবে গোনা হয়। ${noShowLimit} বার নো-শো হলে অ্যাকাউন্টে অর্ডার দেওয়া বন্ধ হয়ে যায়; আবার চালু করতে আমাদের সঙ্গে যোগাযোগ করুন।</p></details>
                    <details class="sb-card sb-card-body mb-2"><summary class="fw-semibold">রেসকিউ বক্স কী?</summary>
                        <p class="mt-2 mb-0">দোকানের বেঁচে যাওয়া পণ্যের একটি সারপ্রাইজ বক্স, নির্দিষ্ট কম দামে। ভেতরে ঠিক কী থাকবে তা দিনভেদে বদলায়, তবে মূল্য সবসময় দামের চেয়ে বেশি।</p></details>
                    <details class="sb-card sb-card-body mb-2"><summary class="fw-semibold">অ্যালার্জি থাকলে?</summary>
                        <p class="mt-2 mb-0">অর্ডারের আগে দোকানকে জিজ্ঞেস করুন, বিশেষ করে রেসকিউ বক্সের ক্ষেত্রে। সন্দেহ থাকলে সেটি না নেওয়াই নিরাপদ।</p></details>
                    <details class="sb-card sb-card-body mb-2"><summary class="fw-semibold">পণ্যে সমস্যা পেলে?</summary>
                        <p class="mt-2 mb-0">ডিলের পেজ থেকে "রিপোর্ট" করুন। কয়েকটি রিপোর্ট এলে ডিলটি নিজে থেকে বন্ধ হয়ে যায় এবং অ্যাডমিন যাচাই করেন।</p></details>
                    <details class="sb-card sb-card-body mb-2"><summary class="fw-semibold">প্রিয় দোকান আর রেটিং</summary>
                        <p class="mt-2 mb-0">দোকানের হার্ট চাপলে নতুন ডিলের খবর পাবেন। পণ্য তোলার পর ১৪ দিনের মধ্যে দোকানকে রেটিং দিতে পারবেন।</p></details>

                    <h2 class="h5 mt-4">বিক্রেতাদের জন্য</h2>
                    <details class="sb-card sb-card-body mb-2"><summary class="fw-semibold">কীভাবে যোগ দেব?</summary>
                        <p class="mt-2 mb-0"><a href="${ctx}/register/seller">বিক্রেতা হিসেবে রেজিস্টার</a> করুন, ইমেইল যাচাই করুন। অ্যাডমিন অনুমোদন দিলে ডিল দিতে পারবেন।</p></details>
                    <details class="sb-card sb-card-body mb-2"><summary class="fw-semibold">খরচ কত?</summary>
                        <p class="mt-2 mb-0">যোগ দেওয়া বিনামূল্যে। শুধু সম্পন্ন অর্ডারে ${commission}% কমিশন, যা মাস শেষে একবারে শেষবাজারকে দেন। "আয়ের হিসাব" পেজে সব দেখতে পাবেন।</p></details>
                    <details class="sb-card sb-card-body mb-2"><summary class="fw-semibold">খাবার নিরাপত্তার দায় কার?</summary>
                        <p class="mt-2 mb-0">বিক্রেতার। শুধু নিরাপদ, খাওয়ার উপযোগী খাবার দিন; সঠিক মেয়াদ লিখুন। পণ্যের ধরন অনুযায়ী সাইট নিজে থেকে বিক্রি বন্ধের সময়সীমা মানে।</p></details>
                    <details class="sb-card sb-card-body mb-2"><summary class="fw-semibold">প্রতিদিনের বক্স</summary>
                        <p class="mt-2 mb-0">রেসকিউ বক্স তৈরির সময় "প্রতিদিন" বেছে নিলে পিকআপ শুরুর ৩ ঘণ্টা আগে বক্সটি প্রতিদিন নিজে থেকে তালিকায় আসবে।</p></details>
                    <details class="sb-card sb-card-body mb-2"><summary class="fw-semibold">বিক্রি না হওয়া পণ্য অনুদান দেওয়া যায়?</summary>
                        <p class="mt-2 mb-0">হ্যাঁ। "অনুদান" পাতায় "পণ্য অনুদান দিন" চেপে পণ্য ও একটি সহযোগী সংস্থা বেছে নিন। সংস্থাটি ইমেইলে খবর পায়, রাজি হলে ৬ অঙ্কের কোড নিয়ে দোকানে আসে। রাজি না হলে বা না এলে পণ্যটি আবার বিক্রির তালিকায় ফিরে যায়।</p></details>

                    <p class="mt-4 small text-muted">আরও প্রশ্ন? দেখুন <a href="${ctx}/terms">শর্তাবলি</a> ও <a href="${ctx}/privacy">গোপনীয়তা নীতি</a>।</p>
                </c:when>
                <c:otherwise>
                    <h1 class="h2">Help and FAQ</h1>
                    <p class="text-muted">How SheshBazar works, in short.</p>

                    <h2 class="h5 mt-4">For customers</h2>
                    <details class="sb-card sb-card-body mb-2"><summary class="fw-semibold">What is SheshBazar?</summary>
                        <p class="mt-2 mb-0">Nearby shops sell items that are close to their expiry date but still safe, at a lower price. You reserve online and collect at the shop. You save money and nothing is wasted.</p></details>
                    <details class="sb-card sb-card-body mb-2"><summary class="fw-semibold">How do I order?</summary>
                        <p class="mt-2 mb-0">Add deals to your cart and check out. The items are held for you for ${holdMinutes} minutes; confirm with Cash on Pickup within that time. You then get a 6-digit pickup code (in the app and by e-mail).</p></details>
                    <details class="sb-card sb-card-body mb-2"><summary class="fw-semibold">How do I pay?</summary>
                        <p class="mt-2 mb-0">In cash at the shop when you collect. Online payment is not available yet.</p></details>
                    <details class="sb-card sb-card-body mb-2"><summary class="fw-semibold">How do I collect?</summary>
                        <p class="mt-2 mb-0">Go to the shop during the pickup time and show your 6-digit code. The shop checks the code and hands over your items.</p></details>
                    <details class="sb-card sb-card-body mb-2"><summary class="fw-semibold">Can I cancel?</summary>
                        <p class="mt-2 mb-0">Yes, free of charge from the order page until the pickup time starts.</p></details>
                    <details class="sb-card sb-card-body mb-2"><summary class="fw-semibold">What if I do not collect?</summary>
                        <p class="mt-2 mb-0">The shop's items go to waste, so it counts as a no-show. After ${noShowLimit} no-shows ordering is paused for the account; contact us to turn it back on.</p></details>
                    <details class="sb-card sb-card-body mb-2"><summary class="fw-semibold">What is a Rescue Box?</summary>
                        <p class="mt-2 mb-0">A surprise box of a shop's surplus items at a fixed low price. The exact contents change from day to day, but they are always worth more than you pay.</p></details>
                    <details class="sb-card sb-card-body mb-2"><summary class="fw-semibold">I have an allergy. What should I do?</summary>
                        <p class="mt-2 mb-0">Ask the shop before ordering, especially for Rescue Boxes. If in doubt, it is safest not to take it.</p></details>
                    <details class="sb-card sb-card-body mb-2"><summary class="fw-semibold">Something was wrong with the item</summary>
                        <p class="mt-2 mb-0">Use "Report" on the deal page. Several reports pause the deal automatically and the admin reviews it.</p></details>
                    <details class="sb-card sb-card-body mb-2"><summary class="fw-semibold">Favourite shops and ratings</summary>
                        <p class="mt-2 mb-0">Tap the heart on a shop to hear about its new deals. After collecting an order you can rate the shop within 14 days.</p></details>

                    <h2 class="h5 mt-4">For sellers</h2>
                    <details class="sb-card sb-card-body mb-2"><summary class="fw-semibold">How do I join?</summary>
                        <p class="mt-2 mb-0"><a href="${ctx}/register/seller">Register as a seller</a> and verify your e-mail. Once the admin approves your shop you can list deals.</p></details>
                    <details class="sb-card sb-card-body mb-2"><summary class="fw-semibold">What does it cost?</summary>
                        <p class="mt-2 mb-0">Joining is free. You pay ${commission}% commission on completed orders only, settled with SheshBazar once at the end of each month. Your Earnings page shows everything.</p></details>
                    <details class="sb-card sb-card-body mb-2"><summary class="fw-semibold">Who is responsible for food safety?</summary>
                        <p class="mt-2 mb-0">The seller. List only safe, edible food with the correct expiry. The site also stops sales automatically before expiry, depending on the type of item.</p></details>
                    <details class="sb-card sb-card-body mb-2"><summary class="fw-semibold">Daily boxes</summary>
                        <p class="mt-2 mb-0">When creating a Rescue Box, choose "Repeat every day" and the box is listed automatically every day, 3 hours before pickup starts.</p></details>
                    <details class="sb-card sb-card-body mb-2"><summary class="fw-semibold">Can I donate items that did not sell?</summary>
                        <p class="mt-2 mb-0">Yes. On the Donations page press "Donate items", then choose the item and a partner organisation. It is told by e-mail and, if it accepts, comes to your shop with a 6-digit code. If it declines or does not come, the item goes back on sale.</p></details>

                    <p class="mt-4 small text-muted">More questions? See the <a href="${ctx}/terms">terms of use</a> and the <a href="${ctx}/privacy">privacy policy</a>.</p>
                </c:otherwise>
            </c:choose>
        </article>
    </div>
</t:page>
