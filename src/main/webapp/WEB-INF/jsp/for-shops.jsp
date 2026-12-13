<t:page title="forShops.title" shareTitle="${lang == 'bn' ? 'শেষবাজারে আপনার দোকান' : 'Sell your surplus items on SheshBazar'}">
    <c:set var="ctx" value="${pageContext.request.contextPath}"/>
    <%-- Example month: 10 Rescue Boxes a day at 150 taka for 30 days; the shop keeps everything except the commission. --%>
    <c:set var="exampleSales" value="${10 * 150 * 30}"/>
    <c:set var="exampleKeep" value="${exampleSales - exampleSales * commissionValue / 100}"/>
    <c:choose>
        <c:when test="${lang == 'bn'}">
            <section class="forshops-hero sb-card sb-card-body mt-2">
                <p class="forshops-kicker">দোকানদারদের জন্য</p>
                <h1>বাড়তি পণ্য ফেলে না দিয়ে বিক্রি করুন</h1>
                <p class="lead mb-3">দিনের শেষে যে রুটি, কেক, মিষ্টি, রান্না করা খাবার, মুদি পণ্য বা পানীয় বেঁচে যায়, শেষবাজারে কম দামে তুলে দিন। কাছের ক্রেতারা অনলাইনে রিজার্ভ করে আপনার দোকানে এসে নিয়ে যান আর টাকা দেন।</p>
                <div class="d-flex flex-wrap gap-2">
                    <a class="btn btn-accent btn-lg" href="${ctx}/register/seller">বিনামূল্যে দোকান খুলুন <i class="bi bi-arrow-right" aria-hidden="true"></i></a>
                    <a class="btn btn-outline-primary btn-lg" href="#how">কীভাবে কাজ করে</a>
                </div>
                <p class="small text-muted mt-2 mb-0">রেজিস্ট্রেশন ফ্রি · কোনো মাসিক চার্জ নেই · যেকোনো সময় বন্ধ করতে পারবেন</p>
            </section>

            <h2 class="h4 mt-5 mb-3">কেন শেষবাজার</h2>
            <div class="row g-3">
                <div class="col-sm-6 col-lg-3"><div class="sb-card sb-card-body h-100"><i class="bi bi-cash-coin fs-2 text-brand" aria-hidden="true"></i><h3 class="h6 mt-2">ফেলে দেওয়ার পণ্য থেকে আয়</h3><p class="small mb-0">যে পণ্য নষ্ট হতো, সেটা থেকেই টাকা আসে।</p></div></div>
                <div class="col-sm-6 col-lg-3"><div class="sb-card sb-card-body h-100"><i class="bi bi-people fs-2 text-brand" aria-hidden="true"></i><h3 class="h6 mt-2">নতুন ক্রেতা</h3><p class="small mb-0">কাছের মানুষ আপনার দোকান চিনতে পারেন, পরে নিয়মিত ক্রেতাও হতে পারেন।</p></div></div>
                <div class="col-sm-6 col-lg-3"><div class="sb-card sb-card-body h-100"><i class="bi bi-percent fs-2 text-brand" aria-hidden="true"></i><h3 class="h6 mt-2">শুধু বিক্রি হলে কমিশন</h3><p class="small mb-0">আগে কোনো টাকা লাগে না। ক্রেতা অর্ডার নিয়ে গেলে তবেই ${commission}% কমিশন, মাস শেষে একবারে।</p></div></div>
                <div class="col-sm-6 col-lg-3"><div class="sb-card sb-card-body h-100"><i class="bi bi-recycle fs-2 text-brand" aria-hidden="true"></i><h3 class="h6 mt-2">অপচয় কম</h3><p class="small mb-0">পরিবেশের জন্য ভালো, আর ক্রেতারাও আপনার দোকানকে মনে রাখেন।</p></div></div>
            </div>

            <h2 class="h4 mt-5 mb-3" id="how">কীভাবে কাজ করে</h2>
            <ol class="forshops-steps">
                <li><strong>দোকান রেজিস্টার করুন।</strong> দোকানের নাম, ঠিকানা আর ম্যাপে অবস্থান দিন। অ্যাডমিন যাচাই করে অনুমোদন দেবেন।</li>
                <li><strong>এক মিনিটে ডিল দিন।</strong> পণ্য, পরিমাণ, দাম আর পিকআপের সময় লিখুন। চাইলে প্রতিদিনের "রেসকিউ বক্স" একবার সেট করে রাখুন, প্রতিদিন নিজে থেকেই উঠবে।</li>
                <li><strong>অর্ডার এলে ফোনে খবর পাবেন।</strong> ক্রেতা রিজার্ভ করলেই নোটিফিকেশন আসে।</li>
                <li><strong>ক্রেতা এসে কোড দেখান, আপনাকে টাকা দেন।</strong> পিকআপ কোড মিলিয়ে অর্ডারটা "দেওয়া হয়েছে" করে দিন। ডেলিভারির ঝামেলা নেই।</li>
            </ol>

            <h2 class="h4 mt-5 mb-3">একটা উদাহরণ</h2>
            <div class="sb-card sb-card-body">
                <p class="mb-2">দিনে ১০টা রেসকিউ বক্স, প্রতিটা ৳১৫০ দামে, মাসে ৩০ দিন:</p>
                <div class="row g-3">
                    <div class="col-6"><div class="stat-tile"><div class="stat-label">মাসের বিক্রি</div><div class="stat-value">৳<fmt:formatNumber value="${exampleSales}" maxFractionDigits="0"/></div></div></div>
                    <div class="col-6"><div class="stat-tile"><div class="stat-label">কমিশন বাদে আপনার আয়</div><div class="stat-value">৳<fmt:formatNumber value="${exampleKeep}" maxFractionDigits="0"/></div></div></div>
                </div>
                <p class="small text-muted mt-2 mb-0">এটা শুধু একটা হিসাবের উদাহরণ, আয়ের নিশ্চয়তা নয়। আসল বিক্রি নির্ভর করে আপনার পণ্য, দাম আর এলাকার ওপর।</p>
            </div>

            <h2 class="h4 mt-5 mb-3">যা যা পাবেন</h2>
            <ul class="forshops-features">
                <li><i class="bi bi-bell" aria-hidden="true"></i> নতুন অর্ডারের ফোন নোটিফিকেশন</li>
                <li><i class="bi bi-hourglass-split" aria-hidden="true"></i> স্টকের মেয়াদ শেষ হয়ে আসার সতর্কতা</li>
                <li><i class="bi bi-box-seam" aria-hidden="true"></i> প্রতিদিনের রেসকিউ বক্স নিজে থেকে</li>
                <li><i class="bi bi-tags" aria-hidden="true"></i> হালাল, নিরামিষ আর অ্যালার্জির ট্যাগ</li>
                <li><i class="bi bi-graph-up" aria-hidden="true"></i> আয়ের হিসাব আর প্রতি সোমবার সাপ্তাহিক রিপোর্ট</li>
                <li><i class="bi bi-qr-code" aria-hidden="true"></i> কাউন্টারে লাগানোর জন্য QR পোস্টার</li>
                <li><i class="bi bi-star" aria-hidden="true"></i> ক্রেতাদের রিভিউ</li>
                <li><i class="bi bi-gift" aria-hidden="true"></i> অন্য দোকান আনলে দুজনেরই এক মাস কমিশন ফ্রি</li>
            </ul>

            <h2 class="h4 mt-5 mb-3">প্রশ্ন ও উত্তর</h2>
            <div class="sb-card sb-card-body forshops-faq">
                <details><summary>কারা যোগ দিতে পারে?</summary><p>বেকারি, মিষ্টির দোকান, রেস্টুরেন্ট, মুদি দোকান, সুপারশপ, যেকোনো দোকান যার দিনের শেষে পণ্য বেঁচে যায়।</p></details>
                <details><summary>ডেলিভারি দিতে হবে?</summary><p>না। ক্রেতা নিজে দোকানে এসে নিয়ে যান, টাকাও দোকানেই দেন।</p></details>
                <details><summary>কমিশন কীভাবে দিতে হয়?</summary><p>সম্পন্ন অর্ডারের ওপর ${commission}%। আয়ের পেজে প্রতিটা অর্ডারের হিসাব থাকে। মাস শেষে বিকাশ, ক্যাশ বা ব্যাংকে অ্যাডমিনকে দিয়ে দেন।</p></details>
                <details><summary>খাবারের মান নিয়ে কী নিয়ম?</summary><p>নিরাপদ, ঠিকভাবে রাখা খাবারই দেবেন, আর সঠিক মেয়াদ লিখবেন। বিস্তারিত <a href="${ctx}/terms">শর্তাবলি</a>তে আছে।</p></details>
                <details><summary>পরে বন্ধ করতে চাইলে?</summary><p>কোনো চুক্তি নেই। ডিল দেওয়া বন্ধ করলেই হলো।</p></details>
            </div>

            <section class="forshops-cta sb-card sb-card-body mt-5 text-center">
                <h2 class="h4">আজই শুরু করুন</h2>
                <p class="mb-3">রেজিস্ট্রেশনে ৫ মিনিট লাগে।</p>
                <a class="btn btn-accent btn-lg" href="${ctx}/register/seller">বিনামূল্যে দোকান খুলুন <i class="bi bi-arrow-right" aria-hidden="true"></i></a>
                <p class="small text-muted mt-2 mb-0">আগে থেকেই অ্যাকাউন্ট আছে? <a href="${ctx}/login?as=SELLER">লগইন করুন</a></p>
            </section>
        </c:when>
        <c:otherwise>
            <section class="forshops-hero sb-card sb-card-body mt-2">
                <p class="forshops-kicker">For shops</p>
                <h1>Sell your surplus items instead of throwing them away</h1>
                <p class="lead mb-3">Bread, cakes, sweets, cooked food, groceries or drinks left at the end of the day: list them on SheshBazar at a lower price. Customers nearby reserve online, come to your shop to collect and pay you there.</p>
                <div class="d-flex flex-wrap gap-2">
                    <a class="btn btn-accent btn-lg" href="${ctx}/register/seller">Open your shop for free <i class="bi bi-arrow-right" aria-hidden="true"></i></a>
                    <a class="btn btn-outline-primary btn-lg" href="#how">How it works</a>
                </div>
                <p class="small text-muted mt-2 mb-0">Free to register · No monthly fee · Stop any time</p>
            </section>

            <h2 class="h4 mt-5 mb-3">Why SheshBazar</h2>
            <div class="row g-3">
                <div class="col-sm-6 col-lg-3"><div class="sb-card sb-card-body h-100"><i class="bi bi-cash-coin fs-2 text-brand" aria-hidden="true"></i><h3 class="h6 mt-2">Income from items you would bin</h3><p class="small mb-0">Items that would go to waste bring in money instead.</p></div></div>
                <div class="col-sm-6 col-lg-3"><div class="sb-card sb-card-body h-100"><i class="bi bi-people fs-2 text-brand" aria-hidden="true"></i><h3 class="h6 mt-2">New customers</h3><p class="small mb-0">People nearby discover your shop and can come back as regulars.</p></div></div>
                <div class="col-sm-6 col-lg-3"><div class="sb-card sb-card-body h-100"><i class="bi bi-percent fs-2 text-brand" aria-hidden="true"></i><h3 class="h6 mt-2">Pay only when you sell</h3><p class="small mb-0">Nothing up front. ${commission}% commission only on collected orders, settled once a month.</p></div></div>
                <div class="col-sm-6 col-lg-3"><div class="sb-card sb-card-body h-100"><i class="bi bi-recycle fs-2 text-brand" aria-hidden="true"></i><h3 class="h6 mt-2">Less waste</h3><p class="small mb-0">Good for the planet, and customers remember shops that care.</p></div></div>
            </div>

            <h2 class="h4 mt-5 mb-3" id="how">How it works</h2>
            <ol class="forshops-steps">
                <li><strong>Register your shop.</strong> Add its name, address and map location. The admin checks and approves it.</li>
                <li><strong>List a deal in a minute.</strong> Item, quantity, price and pickup time. Or set up a daily Rescue Box once and it is listed every day by itself.</li>
                <li><strong>Get new orders on your phone.</strong> A notification arrives as soon as a customer reserves.</li>
                <li><strong>The customer shows a code and pays you.</strong> Match the pickup code and mark the order handed over. No delivery needed.</li>
            </ol>

            <h2 class="h4 mt-5 mb-3">An example</h2>
            <div class="sb-card sb-card-body">
                <p class="mb-2">10 Rescue Boxes a day at ৳150 each, 30 days a month:</p>
                <div class="row g-3">
                    <div class="col-6"><div class="stat-tile"><div class="stat-label">Sales in a month</div><div class="stat-value">৳<fmt:formatNumber value="${exampleSales}" maxFractionDigits="0"/></div></div></div>
                    <div class="col-6"><div class="stat-tile"><div class="stat-label">You keep after commission</div><div class="stat-value">৳<fmt:formatNumber value="${exampleKeep}" maxFractionDigits="0"/></div></div></div>
                </div>
                <p class="small text-muted mt-2 mb-0">Only an example of the arithmetic, not a promise of income. Real sales depend on your items, prices and area.</p>
            </div>

            <h2 class="h4 mt-5 mb-3">What you get</h2>
            <ul class="forshops-features">
                <li><i class="bi bi-bell" aria-hidden="true"></i> Phone notifications for new orders</li>
                <li><i class="bi bi-hourglass-split" aria-hidden="true"></i> Alerts before your stock expires</li>
                <li><i class="bi bi-box-seam" aria-hidden="true"></i> A daily Rescue Box, listed automatically</li>
                <li><i class="bi bi-tags" aria-hidden="true"></i> Halal, vegetarian and allergen tags</li>
                <li><i class="bi bi-graph-up" aria-hidden="true"></i> Earnings page and a weekly report every Monday</li>
                <li><i class="bi bi-qr-code" aria-hidden="true"></i> A QR poster for your counter</li>
                <li><i class="bi bi-star" aria-hidden="true"></i> Customer reviews</li>
                <li><i class="bi bi-gift" aria-hidden="true"></i> Bring another shop: a commission-free month for both</li>
            </ul>

            <h2 class="h4 mt-5 mb-3">Questions</h2>
            <div class="sb-card sb-card-body forshops-faq">
                <details><summary>Who can join?</summary><p>Bakeries, sweet shops, restaurants, grocers, supermarkets: any shop with items left at the end of the day.</p></details>
                <details><summary>Do I have to deliver?</summary><p>No. Customers collect at your shop and pay you there.</p></details>
                <details><summary>How do I pay the commission?</summary><p>${commission}% of completed orders. Your Earnings page lists every order. At the end of the month you pay the admin by bKash, cash or bank.</p></details>
                <details><summary>What are the food safety rules?</summary><p>Sell only safe, properly stored food and give its correct expiry. The details are in the <a href="${ctx}/terms">terms of use</a>.</p></details>
                <details><summary>What if I want to stop?</summary><p>There is no contract. Simply stop listing deals.</p></details>
            </div>

            <section class="forshops-cta sb-card sb-card-body mt-5 text-center">
                <h2 class="h4">Start today</h2>
                <p class="mb-3">Registration takes about 5 minutes.</p>
                <a class="btn btn-accent btn-lg" href="${ctx}/register/seller">Open your shop for free <i class="bi bi-arrow-right" aria-hidden="true"></i></a>
                <p class="small text-muted mt-2 mb-0">Already registered? <a href="${ctx}/login?as=SELLER">Log in</a></p>
            </section>
        </c:otherwise>
    </c:choose>
</t:page>
