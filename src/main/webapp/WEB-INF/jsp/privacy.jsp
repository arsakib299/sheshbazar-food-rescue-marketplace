<t:page title="privacy.title">
    <div class="row justify-content-center py-3 py-md-4">
        <article class="col-12 col-lg-9 sb-card sb-card-body">
            <c:choose>
                <c:when test="${lang == 'bn'}">
                    <h1 class="h2">গোপনীয়তা নীতি</h1>
                    <p class="text-muted small">সর্বশেষ হালনাগাদ: ৪ ডিসেম্বর ২০২৬</p>
                    <p>শেষবাজার একটি বিশ্ববিদ্যালয় প্রকল্প ও ডেমো মার্কেটপ্লেস, যেখানে দোকানগুলো মেয়াদ ঘনিয়ে আসা পণ্য কম দামে বিক্রি করে। এই পাতায় বলা আছে আমরা কোন তথ্য রাখি এবং কেন।</p>
                    <h2 class="h5 mt-4">আমরা যে তথ্য রাখি</h2>
                    <ul>
                        <li><strong>অ্যাকাউন্ট:</strong> নাম, ইমেইল ঠিকানা, মোবাইল নম্বর এবং পাসওয়ার্ড (শুধু নিরাপদ হ্যাশ হিসেবে, আসল পাসওয়ার্ড কখনো রাখা হয় না)।</li>
                        <li><strong>বিক্রেতা:</strong> দোকানের নাম, ঠিকানা, এলাকা, মানচিত্রে অবস্থান, খোলার সময় এবং দোকান ও পণ্যের ছবি।</li>
                        <li><strong>অর্ডার:</strong> কী রিজার্ভ করেছেন, পিকআপ কোড, পেমেন্টের ধরন এবং অর্ডারের অবস্থা।</li>
                        <li><strong>অবস্থান:</strong> আপনি যে এলাকা বা জায়গা বেছে নেন (কাছের দোকান দেখাতে)। ফোনের GPS শুধু আপনি অনুমতি দিলে এক মুহূর্তের জন্য ব্যবহার হয়।</li>
                        <li><strong>কুকি:</strong> লগইন ধরে রাখতে একটি সেশন কুকি, আর ভাষা ও লো-ডেটা পছন্দ মনে রাখতে ব্রাউজারের ছোট সেটিং। কোনো বিজ্ঞাপন বা ট্র্যাকিং কুকি নেই।</li>
                    </ul>
                    <h2 class="h5 mt-4">তথ্য কীভাবে ব্যবহার হয়</h2>
                    <ul>
                        <li>অর্ডার, পিকআপ এবং দোকান যাচাইয়ের মতো মার্কেটপ্লেসের কাজ চালাতে।</li>
                        <li><strong>ইমেইল যাচাই:</strong> আপনার ইমেইল ঠিকানায় একবারের জন্য একটি ৬ অঙ্কের কোড পাঠানো হয়। ইমেইল যায় সাইটের নিজের Gmail অ্যাকাউন্ট থেকে Gmail API-র মাধ্যমে, যার অনুমতি শুধু মেইল পাঠানোর (কারও ইনবক্স পড়ার নয়)। এই কোড ছাড়া আমরা আপনাকে কোনো ইমেইল পাঠাই না।</li>
                    </ul>
                    <h2 class="h5 mt-4">কার সঙ্গে শেয়ার হয়</h2>
                    <p>আমরা কারও তথ্য বিক্রি করি না। আপনি কোনো দোকানে অর্ডার দিলে সেই দোকান আপনার নাম ও অর্ডার দেখতে পায়। সাইট চলে Render-এ, তথ্য থাকে TiDB Cloud ডাটাবেসে; ইমেইল যায় Google-এর মাধ্যমে। বিক্রেতা পণ্য অনুদান দিলে সহযোগী সংস্থা দোকানের ঠিকানা দেখতে পায়, আর অনুদান গ্রহণ করলে বিক্রেতার মোবাইল নম্বরও।</p>
                    <h2 class="h5 mt-4">আপনার অধিকার</h2>
                    <p>অ্যাকাউন্ট পেজ থেকে নাম ও মোবাইল নম্বর বদলাতে পারেন। অ্যাকাউন্ট বা তথ্য মুছে ফেলতে চাইলে প্রকল্পের GitHub পাতায় যোগাযোগ করুন:
                        <a href="https://github.com/arsakib299/sheshbazar-food-rescue-marketplace" rel="noopener">github.com/arsakib299/sheshbazar-food-rescue-marketplace</a>।</p>
                </c:when>
                <c:otherwise>
                    <h1 class="h2">Privacy policy</h1>
                    <p class="text-muted small">Last updated: 4 December 2026</p>
                    <p>SheshBazar is a university project and demo marketplace where shops sell items that are close to their expiry date at a discount. This page explains what we keep and why.</p>
                    <h2 class="h5 mt-4">What we keep</h2>
                    <ul>
                        <li><strong>Account:</strong> name, e-mail address, mobile number and password (only as a secure hash; the password itself is never stored).</li>
                        <li><strong>Sellers:</strong> shop name, address, area, map location, opening hours, and shop and product photos.</li>
                        <li><strong>Orders:</strong> what you reserved, the pickup code, the payment type and the order status.</li>
                        <li><strong>Location:</strong> the area or place you choose (to show nearby shops). Your phone's GPS is used only if you allow it, and only for that moment.</li>
                        <li><strong>Cookies:</strong> one session cookie to keep you logged in, and small browser settings for your language and low-data choice. No advertising or tracking cookies.</li>
                    </ul>
                    <h2 class="h5 mt-4">How it is used</h2>
                    <ul>
                        <li>To run the marketplace: orders, pickups and shop verification.</li>
                        <li><strong>E-mail verification:</strong> a one-time 6-digit code is sent to your e-mail address. It is sent from the site's own Gmail account through the Gmail API, with permission only to send (never to read anyone's inbox). Apart from this code we do not e-mail you.</li>
                    </ul>
                    <h2 class="h5 mt-4">Who it is shared with</h2>
                    <p>We never sell anyone's data. When you order from a shop, that shop sees your name and the order. The site runs on Render, data is stored in a TiDB Cloud database, and e-mail goes through Google. When a seller donates items, the partner organisation sees the shop's address and, after accepting, the seller's mobile number.</p>
                    <h2 class="h5 mt-4">Your choices</h2>
                    <p>You can change your name and mobile number on your account page. To delete your account or data, contact us through the project's GitHub page:
                        <a href="https://github.com/arsakib299/sheshbazar-food-rescue-marketplace" rel="noopener">github.com/arsakib299/sheshbazar-food-rescue-marketplace</a>.</p>
                </c:otherwise>
            </c:choose>
        </article>
    </div>
</t:page>
